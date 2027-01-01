// Waits that sleep. Only in the phone build (and its test build for the PC, scripts/build-test.ps1).
//
// The console gave the game all its hardware threads, so the game waits by asking again at once. On a phone that
// keeps big cores at full speed, and the heat takes the clocks away from the threads that work and from the GPU.
// Both waits are the same functions as in the first Shift (scripts/match.py found them).

#include "generated/default/shift2_funcs.h"

#include "app_layer.h"
#include "race_report.h"
#include "savings.h"

#include <atomic>
#include <algorithm>
#include <array>
#include <chrono>
#include <cstdlib>
#include <filesystem>
#include <format>
#include <fstream>
#include <map>
#include <sstream>
#include <string>
#include <utility>
#include <vector>

#ifdef __ANDROID__
#include <sched.h>
#include <unistd.h>
#endif

#include <rex/logging/log_category.h>
#include <rex/platform/thread.h>
#include <rex/ppc/hook.h>

// One round of Direct3D's waits for the GPU: (state of the wait) -> 1 to go on waiting. It checks the console's
// clock itself, so a round may take any time below its 5 s limit for a hang.
REX_EXTERN(__imp__sub_821CF8F8);
REX_HOOK_RAW(sub_821CF8F8) {
  rex::platform::SleepFor(std::chrono::microseconds(100));
  __imp__sub_821CF8F8(ctx, base);
}

// Sleep(milliseconds). Worker threads call it with 0 while they have nothing to do.
REX_EXTERN(__imp__sub_82B1E870);
REX_HOOK_RAW(sub_82B1E870) {
  if (ctx.r3.u32 == 0) {
    rex::platform::SleepFor(std::chrono::microseconds(500));
    return;
  }
  __imp__sub_82B1E870(ctx, base);
}

namespace {

// 0 leaves the wait as it is. Only phones need it.
#ifdef __ANDROID__
constexpr int kDefaultPollWaitUs = 150;
#else
constexpr int kDefaultPollWaitUs = 0;
#endif

int EnvironmentNumber(const char* variable, int fallback) {
  const char* text = std::getenv(variable);
  return text ? std::atoi(text) : fallback;
}

// Rounds that a waiting thread may still make at full speed, so that an answer that comes at once is not held up, and
// the longest such a round takes. More time than that between two of them means that the thread had work.
constexpr int kQuickRounds = 24;
constexpr auto kLongestEmptyRound = std::chrono::microseconds(100);

}  // namespace

// SleepEx(milliseconds, whether queued calls may run) -> 192 if one ran. The thread "Controller" asks for messages and
// looks whether one of its processes is due, with this and 0 ms in between, which kept one core busy all the time.
// The processes have a period and catch up by the clock, so a short sleep takes nothing from them. As in the first Shift.
REX_EXTERN(__imp__sub_82B1E838);
REX_HOOK_RAW(sub_82B1E838) {
  static const int wait_us = EnvironmentNumber("SHIFT2_POLL_WAIT_US", kDefaultPollWaitUs);
  static thread_local int empty_rounds = 0;
  static thread_local std::chrono::steady_clock::time_point last;
  const bool is_poll = wait_us > 0 && ctx.r3.u32 == 0;
  __imp__sub_82B1E838(ctx, base);
  if (!is_poll) return;
  const auto now = std::chrono::steady_clock::now();
  const bool had_work = ctx.r3.u32 != 0 || now - last > kLongestEmptyRound;
  last = now;
  if (had_work) empty_rounds = 0;
  if (++empty_rounds <= kQuickRounds) return;
  rex::platform::SleepFor(std::chrono::microseconds(wait_us));
  last = std::chrono::steady_clock::now();
}

namespace {

using Clock = std::chrono::steady_clock;

int ReadNumber(const char* variable) {
  const char* text = std::getenv(variable);
  return text ? std::atoi(text) : 0;
}

#ifdef __ANDROID__
// Logs which threads used the processor, as percent of one core. The names are the engine's.
void ReportThreads() {
  static std::map<int, long> before;
  static Clock::time_point since;
  const auto now = Clock::now();
  const double ticks = std::chrono::duration<double>(now - since).count() * double(sysconf(_SC_CLK_TCK));
  std::vector<std::pair<long, std::string>> used;
  std::map<int, long> seen;
  long all = 0;
  std::error_code error;
  for (const auto& entry : std::filesystem::directory_iterator("/proc/self/task", error)) {
    std::ifstream file(entry.path() / "stat");
    std::string line;
    if (!std::getline(file, line)) continue;
    const size_t open = line.find('('), close = line.rfind(')');
    if (open == std::string::npos || close == std::string::npos) continue;
    std::istringstream rest(line.substr(close + 2));
    std::string skipped;
    for (int i = 0; i < 11; ++i) rest >> skipped;
    long user = 0, system = 0;
    rest >> user >> system;
    const int id = std::atoi(line.c_str());
    seen[id] = user + system;
    const auto old = before.find(id);
    const long spent = user + system - (old == before.end() ? 0 : old->second);
    all += spent;
    used.emplace_back(spent, line.substr(open + 1, close - open - 1));
  }
  before = std::move(seen);
  const bool is_first = since == Clock::time_point{};
  since = now;
  if (is_first) return;
  std::sort(used.rbegin(), used.rend());
  std::string text;
  for (size_t i = 0; i < used.size() && i < 10 && used[i].first * 100 >= ticks; ++i)
    text += std::format(" [{}] {:.0f}", used[i].second, used[i].first * 100 / ticks);
  REXLOG_INFO("threads: {:.0f} % of one core in all:{}", all * 100 / ticks, text);
}

// The processor's cores by speed. Phones have slow cores that Android likes to give to a game's threads, and one or two
// that are faster than all others.
struct Cores {
  cpu_set_t best, good, all_but_best;
  int best_count = 0, good_count = 0;

  Cores() {
    CPU_ZERO(&best);
    CPU_ZERO(&good);
    CPU_ZERO(&all_but_best);
    std::vector<std::pair<int, int>> speeds;
    for (int core = 0; core < int(sysconf(_SC_NPROCESSORS_CONF)); ++core) {
      std::ifstream file(std::format("/sys/devices/system/cpu/cpu{}/cpufreq/cpuinfo_max_freq", core));
      int speed = 0;
      if (file >> speed) speeds.emplace_back(speed, core);
    }
    if (speeds.empty()) return;
    const int fastest = std::max_element(speeds.begin(), speeds.end())->first;
    const int slowest = std::min_element(speeds.begin(), speeds.end())->first;
    if (fastest == slowest) return;
    for (const auto& [speed, core] : speeds) {
      if (speed != fastest) CPU_SET(core, &all_but_best);
      if (speed == fastest) {
        CPU_SET(core, &best);
        ++best_count;
      } else if (speed != slowest) {
        CPU_SET(core, &good);
        ++good_count;
      }
    }
    // Two kinds of cores only: the fast ones are for everything.
    if (good_count < 2) good = best, good_count = best_count;
  }
};

// Gives the thread that reads the console's drawing commands the fastest core for itself, as every frame waits for it,
// and the game's other threads the fast ones. The threads that prepare new graphics may use the slow ones too, so that
// a new track is complete sooner. New threads start where the one that made them is, so this looks again.
void PlaceThreads() {
  static const Cores cores;
  if (!cores.good_count) return;
  static std::map<int, const cpu_set_t*> placed;
  std::error_code error;
  for (const auto& entry : std::filesystem::directory_iterator("/proc/self/task", error)) {
    const int id = std::atoi(entry.path().filename().c_str());
    std::ifstream file(entry.path() / "comm");
    std::string name;
    if (id == getpid() || !std::getline(file, name)) continue;
    const cpu_set_t* const place = name.starts_with("GPU Commands")      ? &cores.best
                                   : name.starts_with("Vulkan Pipeline") ? &cores.all_but_best
                                                                          : &cores.good;
    if (const auto known = placed.find(id); known != placed.end() && known->second == place) continue;
    if (sched_setaffinity(id, sizeof(cpu_set_t), place) == 0) placed[id] = place;
  }
  static bool is_logged = false;
  if (!is_logged) REXLOG_INFO("cores: {} for drawing, {} for the game", cores.best_count, cores.good_count);
  is_logged = true;
}
#endif

}  // namespace

// SHIFT2_MAX_FPS holds it to that many a second, because a phone that draws
// more than the eye needs is only hotter. SHIFT2_REPORT is how often to log the threads, in seconds.
static void FinishFrame(u8* base) {
  shift2::ReportFrame(base);
  const int limit = shift2::FrameLimit();
  if (limit > 0) {
    static Clock::time_point next = Clock::now();
    const auto step = std::chrono::nanoseconds(1'000'000'000 / limit);
    const auto now = Clock::now();
    next += step;
    if (next > now) {
      rex::platform::SleepFor(std::chrono::duration_cast<std::chrono::microseconds>(next - now));
    } else if (now - next > step) {
      next = now;  // too late to catch up
    }
  }
#ifdef __ANDROID__
  static const bool does_place = ReadNumber("SHIFT2_PLACE_THREADS") > 0;
  static Clock::time_point placed;
  if (does_place && Clock::now() - placed >= std::chrono::seconds(3)) {
    placed = Clock::now();
    PlaceThreads();
  }
  static const int every = ReadNumber("SHIFT2_REPORT");
  static Clock::time_point last;
  if (every > 0 && Clock::now() - last >= std::chrono::seconds(every)) {
    last = Clock::now();
    ReportThreads();
  }
#endif
}

// Direct3D writes the swap into the GPU's list of commands. The game asks for one picture every second refresh of the
// console's 60 Hz, which holds it at 30. For a limit above that the swap has to come at once, and FinishFrame() keeps the
// time. The game must not see the change, as it compares the value with its own wish every frame. As in the first Shift.
// At 30 it is the same, because the game's main thread waits for its own swap at full speed, a whole core for nothing.
constexpr u32 kDevicePresentInterval = 13872;
constexpr u32 kPresentAtOnce = 0x80000000;
constexpr int kGameFrameRate = 30;
REX_EXTERN(__imp__sub_821D0518);
REX_HOOK_RAW(sub_821D0518) {
  static const bool is_allowed = EnvironmentNumber("SHIFT2_SWAP_AT_ONCE", 1) > 0;
  const int limit = shift2::FrameLimit();  // 0 is none
  if (!is_allowed || (limit > 0 && limit < kGameFrameRate)) {
    __imp__sub_821D0518(ctx, base);
    return;
  }
  const u32 interval = ctx.r3.u32 + kDevicePresentInterval;
  const u32 wish = REX_LOAD_U32(interval);
  REX_STORE_U32(interval, kPresentAtOnce);
  __imp__sub_821D0518(ctx, base);
  REX_STORE_U32(interval, wish);
}

// Direct3D's swap, the one place that hands a finished frame to the console's VdSwap.
REX_EXTERN(__imp__sub_821D0A58);
REX_HOOK_RAW(sub_821D0A58) {
  __imp__sub_821D0A58(ctx, base);
  FinishFrame(base);
}

// One strip instead of three (SHIFT2_ONE_STRIP).
//
// The console's fast memory was too small for the picture with 4 samples a pixel, so the game draws the main scene
// three times, for 256 lines at a time, and what is on an edge between two strips is drawn twice. With one sample a
// pixel (the engine's msaa_off, without which this must stay off) color, at tile 1024, and depth, at 0, take 720
// tiles each: it all fits. The menu and the light picture have two strips with more bytes a pixel, and keep them.
namespace {

bool DrawsOneStrip() {
  static const bool is_on = ReadNumber("SHIFT2_ONE_STRIP") > 0;
  return is_on;
}

/** Whether these are the main scene's strips, each a left, top, right and bottom: three as wide as the picture. */
bool AreSceneStrips(u8* base, u32 rects, u32 count) {
  if (!DrawsOneStrip() || count != 3 || rects == 0) return false;
  u32 bottom = 0;
  for (u32 rect = rects; rect != rects + 48; rect += 16) {
    if (REX_LOAD_U32(rect) != 0 || REX_LOAD_U32(rect + 4) != bottom || REX_LOAD_U32(rect + 8) != 1280) return false;
    bottom = REX_LOAD_U32(rect + 12);
  }
  return bottom == 720;
}

/**
 * Strips of its own for one call of Direct3D, on the game's stack, the first being the whole picture. The game's list must
 * stay as it is: several of its threads record the scene at once and all read that list. Direct3D copies what it is given,
 * and none of the two functions has arguments on the stack.
 */
class WholeStrip {
 public:
  WholeStrip(PPCContext& ctx, u8* base, PPCRegister& rects) : ctx_(ctx), stack_(ctx.r1.u32) {
    constexpr u32 kFrame = 144, kStrips = 80;
    const u32 frame = stack_ - kFrame;
    REX_STORE_U32(frame, stack_);
    for (u32 i = 0; i < 48; i += 4) REX_STORE_U32(frame + kStrips + i, REX_LOAD_U32(rects.u32 + i));
    REX_STORE_U32(frame + kStrips + 12, 720);
    rects.u64 = frame + kStrips;
    ctx_.r1.u64 = frame;
  }
  ~WholeStrip() { ctx_.r1.u64 = stack_; }
  WholeStrip(const WholeStrip&) = delete;
  WholeStrip& operator=(const WholeStrip&) = delete;

 private:
  PPCContext& ctx_;
  u32 stack_;
};

/**
 * Two bits a strip say where to draw what follows; with one strip those of the other two mean the first as well.
 * Only for the masks of the scene's objects, which one function sets (sub_82A0B4C8).
 */
void FoldStrips(PPCContext& ctx) {
  const u32 mask = ctx.r4.u32;
  if (mask & 0x3C) ctx.r4.u64 = (mask & ~0x3Fu) | ((mask | mask >> 2 | mask >> 4) & 3);
}

/** Whether Direct3D's device, or one that records, draws the scene as one strip. */
bool IsOneStrip(u8* base, u32 device) { return DrawsOneStrip() && REX_LOAD_U32(device + 12996) == 1; }

bool IsFromScene(const PPCContext& ctx) { return ctx.lr >= 0x82A0B4C8 && ctx.lr < 0x82A0C400; }

}  // namespace

// SetPredication: (device, strips), 0 for all.
REX_EXTERN(__imp__sub_821B6FE8);
REX_HOOK_RAW(sub_821B6FE8) {
  const u32 device = ctx.r3.u32;
  const u32 mask = ctx.r4.u32;
  if (IsOneStrip(base, device) && (mask & 0x3C)) {
    if (IsFromScene(ctx)) {
      FoldStrips(ctx);
    } else if ((mask & 3) == 0) {
      // The game gives each strip its own place on the screen this way. With one strip nothing holds the others
      // back, so what is only for them gets an empty mask, which Direct3D itself cannot ask for: the last word of
      // the packet that it has just written, and the one that it repeats.
      __imp__sub_821B6FE8(ctx, base);
      REX_STORE_U32(REX_LOAD_U32(device + 48), 0);
      REX_STORE_U32(device + 12956, 0);
      return;
    }
  }
  __imp__sub_821B6FE8(ctx, base);
}

// The same for what goes into a command buffer: (device, strips, strips of the whole buffer).
REX_EXTERN(__imp__sub_821D56B0);
REX_HOOK_RAW(sub_821D56B0) {
  if (IsOneStrip(base, ctx.r3.u32) && IsFromScene(ctx)) FoldStrips(ctx);
  __imp__sub_821D56B0(ctx, base);
}

// BeginCommandBuffer: (device, buffer, flags, two masks, rectangles, strips). The scene is recorded into these.
REX_EXTERN(__imp__sub_821D4C98);
REX_HOOK_RAW(sub_821D4C98) {
  if (!AreSceneStrips(base, ctx.r8.u32, ctx.r9.u32)) {
    __imp__sub_821D4C98(ctx, base);
    return;
  }
  const WholeStrip whole(ctx, base, ctx.r8);
  ctx.r9.u64 = 1;
  __imp__sub_821D4C98(ctx, base);
}

// BeginTiling: (device, flags, strips, rectangles, clear color, depth, stencil).
REX_EXTERN(__imp__sub_821B7158);
REX_HOOK_RAW(sub_821B7158) {
  if (!AreSceneStrips(base, ctx.r6.u32, ctx.r5.u32)) {
    __imp__sub_821B7158(ctx, base);
    return;
  }
  const WholeStrip whole(ctx, base, ctx.r6);
  ctx.r5.u64 = 1;
  // It also clears the first strip, but no more than the surfaces hold: color 0 and depth of the device, whose
  // height less one is 15 bits from bit 3 of the size. The scene itself needs their own size again.
  std::array<std::pair<u32, u32>, 2> sizes = {};
  for (u32 i = 0; i < 2; ++i) {
    const u32 surface = REX_LOAD_U32(ctx.r3.u32 + (i ? 12704 : 12688));
    if (surface == 0) continue;
    sizes[i] = {surface + 36, REX_LOAD_U32(surface + 36)};
    REX_STORE_U32(surface + 36, (sizes[i].second & ~0x3FFF8u) | (720 - 1) << 3);
  }
  __imp__sub_821B7158(ctx, base);
  for (const auto& [address, size] : sizes) {
    if (address != 0) REX_STORE_U32(address, size);
  }
}

// SetRenderTarget: (device, index, surface). Before the objects, the game fills the scene's depth from an earlier pass
// with a color target of its own, as high as one strip, and Direct3D cuts viewport and window to that height.
REX_EXTERN(__imp__sub_821C67F8);
REX_HOOK_RAW(sub_821C67F8) {
  const u32 device = ctx.r3.u32;
  const u32 surface = ctx.r5.u32;
  if (surface != 0 && ctx.r4.u32 == 0 && IsOneStrip(base, device) && (REX_LOAD_U8(device + 11068) & 0x20) &&
      REX_LOAD_U32(device + 12976) != surface) {
    const u32 size = REX_LOAD_U32(surface + 36);
    constexpr u32 kStrip = (1280 - 1) << 18 | (256 - 1) << 3;
    if ((size & ~7u) == kStrip) REX_STORE_U32(surface + 36, (size & ~0x3FFF8u) | (720 - 1) << 3);
  }
  __imp__sub_821C67F8(ctx, base);
}

// Whether the cube was redrawn in this frame. With "game.reflections" it takes turns.
static std::atomic<bool> g_is_cube_drawn{true};

// Redraws sides of the cube that the cars reflect: (cube, kind, whether to do half as many). Each camera asks for some
// sides a frame, three in a race, and those that waited longest come first, so with fewer (SHIFT2_REFLECTION_SIDES)
// they still take turns. A new cube gets all six at once: the game marks it at 556. Only the race's own cube.
REX_EXTERN(__imp__sub_82719020);
REX_HOOK_RAW(sub_82719020) {
  static const int most = ReadNumber("SHIFT2_REFLECTION_SIDES");
  const u32 cube = ctx.r3.u32;
  const bool is_race = ctx.lr >= 0x82291720 && ctx.lr < 0x82291C00;
  const u32 sides = is_race && most > 0 ? REX_LOAD_U32(cube + 548) : 0;
  static shift2::Turns turns;
  g_is_cube_drawn = !is_race || REX_LOAD_U32(cube + 556) != 0 || turns.IsNext(shift2::ReflectionTurns());
  if (!g_is_cube_drawn) {
    REX_STORE_U8(cube + 560, 0);  // The sides to draw, one bit each.
    return;
  }
  if (sides <= u32(most) || sides > 6) {
    __imp__sub_82719020(ctx, base);
    return;
  }
  // Half of one would be none, for ever.
  if (ctx.r5.u32 != 0 && sides / 2 <= u32(most)) {
    __imp__sub_82719020(ctx, base);
    return;
  }
  ctx.r5.u64 = 0;
  REX_STORE_U32(cube + 548, u32(most));
  __imp__sub_82719020(ctx, base);
  REX_STORE_U32(cube + 548, sides);
}

// Into how many strips to divide a pass: the game tries one to five until all layers fit the console's 2,048 tiles, and
// answers with the strips (0 for one), their width and their height, at the addresses on the stack. The light picture
// (two colors and depth, then one color with twice the bytes) needs 2,160 and got two strips, so its 500 objects were
// drawn twice. The engine has room for 4,096, and the game then lays the layers out by itself (SHIFT2_ONE_LIGHT).
REX_EXTERN(__imp__sub_829F5AA8);
REX_HOOK_RAW(sub_829F5AA8) {
  static const bool is_on = ReadNumber("SHIFT2_ONE_LIGHT") > 0;
  const bool is_picture = ctx.r3.u32 == 1280 && ctx.r4.u32 == 720;
  const u32 strips = REX_LOAD_U32(ctx.r1.u32 + 100);
  const u32 height = REX_LOAD_U32(ctx.r1.u32 + 116);
  __imp__sub_829F5AA8(ctx, base);
  if (is_on && is_picture && REX_LOAD_U32(strips) == 2 && REX_LOAD_U32(height) == 384) {
    REX_STORE_U32(strips, 0);
    REX_STORE_U32(height, 720);
  }
}

// Two blurs of that cube into soft light for the cars, all six sides each, every frame. With the cube itself redrawn a
// side at a time, each is made every third frame, in turns; what they draw into stays as it is until then.
static bool IsBlurDue(const PPCContext& ctx, int turn, int& calls) {
  static const bool is_on = ReadNumber("SHIFT2_REFLECTION_SIDES") > 0;
  const bool is_race = ctx.lr >= 0x82299EF8 && ctx.lr < 0x8229A210;
  if (is_race && !g_is_cube_drawn) return false;
  return !is_on || !is_race || calls++ % 3 == turn;
}

REX_EXTERN(__imp__sub_82719398);
REX_HOOK_RAW(sub_82719398) {
  static int calls = 0;
  if (IsBlurDue(ctx, 0, calls)) __imp__sub_82719398(ctx, base);
}

REX_EXTERN(__imp__sub_827198D0);
REX_HOOK_RAW(sub_827198D0) {
  static int calls = 0;
  if (IsBlurDue(ctx, 1, calls)) __imp__sub_827198D0(ctx, base);
}

// Starts a film: (films, film, whether a button may end it). The game's list of films says "always", "once seen" or
// "never", and the welcome film of the career, 87 s, is one of the last. Here a button ends each of them.
REX_EXTERN(__imp__sub_825BFB50);
REX_HOOK_RAW(sub_825BFB50) {
  ctx.r5.u64 = 1;
  __imp__sub_825BFB50(ctx, base);
}

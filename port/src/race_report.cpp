// Developer aid: SHIFT2_RACE_REPORT=<seconds> logs lines that start with "race:". Off unless the variable is set.
//   frames a second and the longest frame; for each process of the threads "Controller" its wished period, how often it
//   ran and how often it gave up time it could not catch up; the player's speed, and from the first movement on the
//   seconds to 100 km/h and the way after 5 and 10 s. All of it by the real clock, so a game that runs too fast or too
//   slow at another frame rate shows here.

#include "race_report.h"

#include "generated/default/shift2_funcs.h"

#include <algorithm>
#include <atomic>
#include <bit>
#include <chrono>
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <format>
#include <map>
#include <mutex>
#include <string>
#include <vector>

#include <rex/logging/log_category.h>
#include <rex/ppc/hook.h>

namespace {

using Clock = std::chrono::steady_clock;

const int g_every = [] {
  const char* text = std::getenv("SHIFT2_RACE_REPORT");
  return text ? std::atoi(text) : 0;
}();

// A process of the game's scheduler.
constexpr u32 kName = 132, kPeriodMs = 336, kGivenUp = 400;
struct Process {
  std::string name;
  int runs = 0;
  u32 period_ms = 0, given_up = 0;
};
std::mutex g_lock;
std::map<u32, Process> g_processes;

// Data of the game, to count how many frames see each piece of it changed since the frame before. What moves on the
// screen has to change in every frame, or a higher frame rate only shows the same picture twice.
constexpr u32 kPiece = 16;
struct Watched {
  const char* name;
  u32 size;
  std::atomic<u32> address{0};
  std::vector<u8> before = std::vector<u8>(size), now = std::vector<u8>(size);
  std::vector<int> changes = std::vector<int>(size / kPiece);

  void Look(u8* base) {
    const u32 from = address;
    if (!from) return;
    for (u32 i = 0; i < size; i += 4) {
      const u32 word = REX_LOAD_U32(from + i);
      std::memcpy(now.data() + i, &word, 4);
    }
    for (u32 i = 0; i < changes.size(); ++i)
      changes[i] += std::memcmp(&now[i * kPiece], &before[i * kPiece], kPiece) != 0;
    now.swap(before);
  }

  /** "times a second x pieces", with where the first of them is. */
  std::string Take(double time, int frames) {
    std::map<int, std::pair<int, u32>> found;
    for (u32 i = 0; i < changes.size(); ++i) {
      if (changes[i] > frames / 10) {
        auto& entry = found.try_emplace(changes[i], 0, i * kPiece).first->second;
        ++entry.first;
      }
      changes[i] = 0;
    }
    std::string text;
    for (const auto& [count, entry] : found) text += std::format(" {:.1f}x{}@{:X}", count / time, entry.first, entry.second);
    return text;
  }
};
constexpr u32 kCameras = 1168;  // in the process "CameraManager"
constexpr u32 kFinalCamera = 0x3F80, kFinalCameraBytes = 256;  // what the picture is drawn with
Watched g_cameras{"the cameras", 53376}, g_car{"the car", 2048};

// The player's car.
constexpr u32 kVelocity = 0x1C;  // three floats, metres a second
float g_speed = 0, g_way = 0, g_top = 0;
std::atomic<bool> g_is_moving{false};
Clock::time_point g_moved_at, g_last_look;
double g_to_100 = 0;
int g_marks = 0;

double Seconds(Clock::duration time) { return std::chrono::duration<double>(time).count(); }

}  // namespace

// Runs a process (r3) once.
REX_EXTERN(__imp__sub_82A96F00);
REX_HOOK_RAW(sub_82A96F00) {
  if (g_every > 0) {
    std::lock_guard guard(g_lock);
    Process& process = g_processes[ctx.r3.u32];
    ++process.runs;
    process.period_ms = u32(std::bit_cast<double>(REX_LOAD_U64(ctx.r3.u32 + kPeriodMs)));  // Shift 2 counts it as a double
    process.given_up = REX_LOAD_U32(ctx.r3.u32 + kGivenUp);
    if (process.name.empty()) {
      const u32 name = REX_LOAD_U32(ctx.r3.u32 + kName);
      for (u32 i = 0; name && i < 40 && REX_LOAD_U8(name + i); ++i) process.name += char(REX_LOAD_U8(name + i));
      if (process.name.empty()) process.name = std::format("{:08X}", ctx.r3.u32);
      if (process.name == "CameraManager") g_cameras.address = REX_LOAD_U32(ctx.r3.u32 + kCameras);
      if (process.name == "CameraManager" && std::getenv("SHIFT2_RACE_LOOK"))
        for (u32 i = 1100; i < 1400; i += 4) REXLOG_INFO("race: camera process {:08X} +{} = {:08X}", ctx.r3.u32, i, REX_LOAD_U32(ctx.r3.u32 + i));
    }
  }
  __imp__sub_82A96F00(ctx, base);
}

// The turbo gauge, once a frame: r4 is the player's physics object.
REX_EXTERN(__imp__sub_823F9E58);
REX_HOOK_RAW(sub_823F9E58) {
  if (g_every > 0 && ctx.r4.u32) {
    g_car.address = ctx.r4.u32;
    float square = 0;
    for (u32 i = 0; i < 3; ++i) {
      const float part = std::bit_cast<float>(REX_LOAD_U32(ctx.r4.u32 + kVelocity + i * 4));
      square += part * part;
    }
    const auto now = Clock::now();
    g_speed = std::sqrt(square);
    g_top = std::max(g_top, g_speed);
    if (!g_is_moving && g_speed > 0.5f) {
      g_is_moving = true;
      g_moved_at = g_last_look = now;
    }
    if (g_is_moving) {
      const double since = Seconds(now - g_moved_at);
      g_way += g_speed * float(Seconds(now - g_last_look));
      g_last_look = now;
      if (g_to_100 == 0 && g_speed * 3.6f >= 100) {
        g_to_100 = since;
        REXLOG_INFO("race: 100 km/h after {:.2f} s and {:.1f} m", since, g_way);
      }
      if (g_marks < 2 && since >= 5 * (g_marks + 1)) {
        ++g_marks;
        REXLOG_INFO("race: after {:.2f} s {:.1f} m, {:.1f} km/h", since, g_way, g_speed * 3.6f);
      }
    }
  }
  __imp__sub_823F9E58(ctx, base);
}

// Who drives the player's car (r4): 2 the computer, as before the start, else the player.
REX_EXTERN(__imp__sub_8231A858);
REX_HOOK_RAW(sub_8231A858) {
  if (g_every > 0) REXLOG_INFO("race: driver is {}", ctx.r4.u32);
  // SHIFT2_RACE_AI=1: the computer drives all the time (and no message says so), for whole races without a player.
  static const bool is_computer = std::getenv("SHIFT2_RACE_AI") != nullptr;
  if (is_computer) {
    ctx.r4.u64 = 2;
    ctx.r6.u64 = 0;
  }
  __imp__sub_8231A858(ctx, base);
}

namespace shift2 {

double RaceTime() { return g_is_moving ? Seconds(Clock::now() - g_moved_at) : -1; }

void ReportFrame(u8* base) {
  if (g_every <= 0) return;
  g_cameras.Look(base);
  g_car.Look(base);
  // SHIFT2_RACE_DUMP=<file>: the time, the final camera and the car as they are in each frame, while the car moves.
  static std::FILE* const dump = std::getenv("SHIFT2_RACE_DUMP") ? std::fopen(std::getenv("SHIFT2_RACE_DUMP"), "wb") : nullptr;
  if (dump && g_is_moving) {
    const double at = Seconds(Clock::now() - g_moved_at);
    std::fwrite(&at, sizeof at, 1, dump);
    std::fwrite(g_cameras.before.data() + kFinalCamera, 1, kFinalCameraBytes, dump);
    std::fwrite(g_car.before.data(), 1, g_car.size, dump);
    std::fflush(dump);
  }
  static Clock::time_point since = Clock::now(), before = since;
  static int frames = 0;
  static Clock::duration longest{};
  const auto now = Clock::now();
  longest = std::max(longest, now - before);
  before = now;
  ++frames;
  const double time = Seconds(now - since);
  if (time < g_every) return;
  std::string text;
  {
    std::lock_guard guard(g_lock);
    for (auto& [address, process] : g_processes) {
      // One run for each frame is not worth a word.
      if (process.period_ms || std::abs(process.runs - frames) > frames / 10)
        text += std::format("; {} ({} ms) {:.1f}, {} given up", process.name, process.period_ms, process.runs / time,
                            process.given_up);
      process.runs = 0;
    }
  }
  for (Watched* data : {&g_cameras, &g_car}) {
    const std::string changes = data->Take(time, frames);
    if (!changes.empty()) REXLOG_INFO("race: changes of {}, times a second x pieces:{}", data->name, changes);
  }
  REXLOG_INFO("race: {:.1f} fps, longest {:.1f} ms, {:.0f} km/h{}", frames / time, Seconds(longest) * 1000, g_speed * 3.6f,
              text);
  since = now;
  frames = 0;
  longest = {};
}

}  // namespace shift2

#include "savings.h"

#include "generated/default/shift2_funcs.h"

#include <algorithm>
#include <array>
#include <atomic>
#include <bit>
#include <cstdlib>
#include <mutex>
#include <string>
#include <unordered_map>
#include <utility>

#include <rex/kernel/guest_memory.h>
#include <rex/kernel/title_runtime.h>
#include <rex/logging/log_category.h>
#include <rex/ppc/hook.h>
#include <rex/ppc/midasm.h>

// The ideas are those of the first Shift's savings.cpp, whose places ProjectShift found (MIT, Copyright (c) 2026
// Punit Ranjan, https://github.com/punitr2007/ProjectShift). The places here were found by comparing the two games.

namespace {

int EnvironmentNumber(const char* variable, int fallback) {
  const char* text = std::getenv(variable);
  return text ? std::atoi(text) : fallback;
}

constexpr int kGameHeight = 720;
constexpr u32 kRenderer = 0x833C6E20;

struct Saving {
  std::string_view name;
  std::atomic<int> value;
};
Saving g_mirrors{"game.mirrors", EnvironmentNumber("SHIFT2_MIRRORS", 1)};
Saving g_reflections{"game.reflections", EnvironmentNumber("SHIFT2_REFLECTIONS", 1)};
Saving g_gauges{"game.gauges", EnvironmentNumber("SHIFT2_GAUGES", 1)};
Saving g_race_blur{"game.race_blur", EnvironmentNumber("SHIFT2_RACE_BLUR", 1)};
Saving g_shadow_size{"game.shadow_size", EnvironmentNumber("SHIFT2_SHADOW_SIZE", 1024)};

}  // namespace

bool shift2::Turns::IsNext(int nth) {
  constexpr auto kLongestWait = std::chrono::milliseconds(30);
  if (nth <= 0) return false;
  const Clock::time_point now = Clock::now();
  if (count++ % u32(nth) != 0 && now - last < kLongestWait) return false;
  last = now;
  return true;
}

int shift2::ReflectionTurns() { return g_reflections.value.load(std::memory_order_relaxed); }

bool shift2::ChangeSaving(std::string_view name, const std::string& value) {
  for (Saving* saving : {&g_mirrors, &g_reflections, &g_gauges, &g_race_blur, &g_shadow_size}) {
    if (saving->name != name) continue;
    saving->value = std::atoi(value.c_str());
    return true;
  }
  return false;
}

// The game's table for its 1280x720 output: the 3D picture's own width and height, samples (0 is 1, 1 is 2, 2 is 4), a flag,
// the number of strips and each strip's rectangle. The console's video memory needs three strips for 4 samples. With
// SHIFT2_SCENE_HEIGHT the picture becomes smaller and has one sample and one strip; the display stays as sharp as it was.
int shift2::SceneHeight() {
  static const int height = [] {
    const int wanted = EnvironmentNumber("SHIFT2_SCENE_HEIGHT", 0);
    return wanted >= 360 && wanted <= kGameHeight ? wanted / 36 * 36 : 0;
  }();
  return height;
}

float shift2::PictureShape() {
  static const float shape = std::clamp(float(EnvironmentNumber("SHIFT2_SHAPE", 0)) / 1000, 16.0f / 9, 32.0f / 9);
  return shape;
}

constexpr u32 kShape = 1680;
REX_EXTERN(__imp__sub_829F3EB8);
REX_HOOK_RAW(sub_829F3EB8) {
  constexpr u32 kScene = 0x82073908 + 108, kWords = 2;
  if (const u32 height = u32(shift2::SceneHeight())) {
    const u32 width = height * 16 / 9;
    rex::kernel::GuestMemory* memory = REX_GUEST_MEMORY();
    if (memory && REX_LOAD_U32(kScene) == 1280 && memory->Protect(kScene, kWords * 4, rex::kernel::GuestProtect::kReadWrite)) {
      const std::array<u32, kWords> words = {width, height};
      for (u32 i = 0; i < kWords; ++i) memory->Store(kScene + i * 4, rex::be_u32(words[i]));
      (void)memory->Protect(kScene, kWords * 4, rex::kernel::GuestProtect::kReadOnly);
      REXLOG_INFO("app: the 3D picture is {}x{}", width, height);
    }
  }
  const u32 display = ctx.r3.u32;
  __imp__sub_829F3EB8(ctx, base);
  // How wide the picture is for its height. The game knows 4:3 and 16:9 and asks here for all that depends on it.
  if (const float shape = shift2::PictureShape(); shape > 16.0f / 9) {
    REXLOG_INFO("app: the picture is {:.3f} times as wide as high, the game said {:.3f}", shape, std::bit_cast<float>(REX_LOAD_U32(display + kShape)));
    REX_STORE_U32(display + kShape, std::bit_cast<u32>(shape));
  }
}

// Memory that the game can read and never gives to anything else. Its own allocator is no place for what has to last: while
// a track loads it hands out memory that is used again afterwards.
static u32 OwnMemory(u32 size) {
  rex::kernel::GuestMemory* memory = REX_GUEST_MEMORY();
  if (!memory) return 0;
  const auto address = memory->Allocate(size, 16, rex::kernel::GuestProtect::kReadWrite, rex::kernel::GuestHeap::kSystem);
  if (!address) REXLOG_WARN("app: no memory for the smaller 3D picture");
  return address ? *address : 0;
}

// The part of a target that a view covers, as shares of its size: left, top, width and height at +24. (camera manager,
// view) -> that of the view. The game draws the mirror into a corner of large targets this way and takes care of all
// that follows from it, so the 3D picture gets a smaller part as well. What comes after it asks here too and gets all.
REX_EXTERN(__imp__sub_82997730);
REX_HOOK_RAW(sub_82997730) {
  __imp__sub_82997730(ctx, base);
  const u32 height = u32(shift2::SceneHeight());
  if (height == 0 || height == kGameHeight || ctx.r3.u32 == 0) return;
  constexpr std::array<u32, 6> kFromScene = {0x82292348, 0x8229516C, 0x82295248, 0x8229537C, 0x82296260, 0x8229702C};
  const auto site = std::find(kFromScene.begin(), kFromScene.end(), u32(ctx.lr));
  if (site == kFromScene.end()) return;
  constexpr u32 kSize = 128;
  static std::mutex lock;
  static std::unordered_map<u32, u32> copies;
  std::lock_guard guard(lock);
  const u32 whole = ctx.r3.u32;
  u32& copy = copies[whole];
  if (copy == 0) {
    copy = OwnMemory(kSize);
    if (copy == 0) return;
  }
  for (u32 i = 0; i < kSize; i += 4) {
    u32 value = REX_LOAD_U32(whole + i);
    if (i >= 24 && i < 40) value = std::bit_cast<u32>(std::bit_cast<float>(value) * float(height) / kGameHeight);
    REX_STORE_U32(copy + i, value);
  }
  ctx.r3.u64 = copy;
}

// The picture of the lights has a part of its own, whose width and height the game sets in every frame. Other threads read
// it right after that, so it has to be right from the start.
REX_MIDASM_HOOK(LightShare, (PPCRegister & share)) {
  const u32 height = u32(shift2::SceneHeight());
  if (height != 0) share.f64 = double(float(share.f64 * height / kGameHeight));
}
REX_MIDASM_AT(LightShare, 0x82294458, before, f1);
REX_MIDASM_AT(LightShare, 0x82294480, before, f1);
REX_MIDASM_AT(LightShare, 0x822944A8, before, f1);
REX_MIDASM_AT(LightShare, 0x822944CC, before, f1);

// Passes over the whole picture need that share to find their place in the picture of the lights. The objects of the 3D
// picture find theirs by where they are drawn, which is in the smaller part already, so they are told the game's own.
REX_MIDASM_HOOK(ObjectsLightShare, (PPCRegister & width, PPCRegister& height)) {
  const u32 lines = u32(shift2::SceneHeight());
  if (lines == 0) return;
  width.f64 = double(float(width.f64 * kGameHeight / lines));
  height.f64 = double(float(height.f64 * kGameHeight / lines));
}
REX_MIDASM_AT(ObjectsLightShare, 0x822962F0, before, f1, f2);
REX_MIDASM_AT(ObjectsLightShare, 0x82296BFC, before, f1, f2);
REX_MIDASM_AT(ObjectsLightShare, 0x822970B8, before, f1, f2);
REX_MIDASM_AT(ObjectsLightShare, 0x82295404, before, f1, f2);

// The finished 3D picture fills one corner of its texture. The passes after it are told that the texture is only as large
// as that corner, which makes them enlarge it. Its lines stay as long as they are.
static thread_local u32 g_scene_size = 0;

REX_MIDASM_HOOK(SceneTexture, (u32 texture, u8* texture_here)) {
  const u32 height = u32(shift2::SceneHeight());
  if (height == 0 || height == kGameHeight || texture == 0) return;
  u8* const base = texture_here - texture;
  g_scene_size = REX_LOAD_U32(texture + 56) + 36;
  REX_STORE_U32(g_scene_size, (height * 16 / 9 - 1) | (height - 1) << 13);
}
REX_MIDASM_AT(SceneTexture, 0x822958D8, before, r3, r3);

// Says how large the textures of the depth are, while a pass reads them that takes them as a whole.
static void SetDepthSize(u8* base, bool as_scene) {
  const u32 height = as_scene ? u32(shift2::SceneHeight()) : kGameHeight;
  const u32 renderer = REX_LOAD_U32(kRenderer);
  for (const u32 number : {2u, 7u}) {
    const u32 texture = REX_LOAD_U32(renderer + (592 + number) * 4);
    if (texture != 0) REX_STORE_U32(REX_LOAD_U32(texture + 56) + 36, (height * 16 / 9 - 1) | (height - 1) << 13);
  }
}

// The soft shadows in corners, a picture of half the size made from the depth.
REX_EXTERN(__imp__sub_8229C5B0);
REX_HOOK_RAW(sub_8229C5B0) {
  if (shift2::SceneHeight() == 0 || shift2::SceneHeight() == kGameHeight) return __imp__sub_8229C5B0(ctx, base);
  SetDepthSize(base, true);
  __imp__sub_8229C5B0(ctx, base);
  SetDepthSize(base, false);
}

// The dark edge is a shape before the finished picture that compares its depth with what the 3D picture left behind. That
// covers the corner only, so the shape is drawn at the very front. What used to hold it back is black already. The glare of
// the sun is drawn right after it, in the same way.
static thread_local bool g_is_dark_edge = false;
REX_EXTERN(__imp__sub_82297D48);
REX_HOOK_RAW(sub_82297D48) {
  g_is_dark_edge = shift2::SceneHeight() != 0 && shift2::SceneHeight() != kGameHeight;
  __imp__sub_82297D48(ctx, base);
  g_is_dark_edge = false;
}

// Looks up in the depth whether something covers each light that can glare: (tester, depth, view, scale of the places).
// For the 3D picture the game's scale is 1, a constant that it puts on its stack, and the sun was hidden behind what is
// lower in the picture.
REX_EXTERN(__imp__sub_827230E0);
REX_HOOK_RAW(sub_827230E0) {
  constexpr u32 kFromScene = 0x82292B40;
  const u32 height = u32(shift2::SceneHeight());
  if (height != 0 && u32(ctx.lr) == kFromScene) {
    for (const u32 axis : {0u, 4u}) REX_STORE_U32(ctx.r6.u32 + axis, std::bit_cast<u32>(float(height) / kGameHeight));
  }
  __imp__sub_827230E0(ctx, base);
}

// Smoke, dust and grass fade where they touch something, for which they look up the depth at their place in the picture. They
// take the renderer's texture as a whole, so they get one of their own that says how large the filled corner is. Their
// drawing is recorded and played back later, which is why the real one can't be changed for a moment.
constexpr u32 kDepthCopySize = 256, kDepthCopyTexture = kDepthCopySize - 64;
REX_MIDASM_HOOK(ParticleDepth, (PPCRegister & texture, u8* texture_here)) {
  const u32 real = texture.u32, height = u32(shift2::SceneHeight());
  if (height == 0 || height == kGameHeight || real == 0) return;
  static const u32 copy = OwnMemory(kDepthCopySize);
  if (copy == 0) return;
  u8* const base = texture_here - real;
  const u32 inside = REX_LOAD_U32(real + 56);
  if (inside == 0) return;
  // The object, and the part of it that belongs to Direct3D behind it: 52 bytes, of which the size is at +36.
  for (u32 i = 0; i < 128; i += 4) REX_STORE_U32(copy + i, i == 56 ? copy + kDepthCopyTexture : REX_LOAD_U32(real + i));
  for (u32 i = 0; i < 52; i += 4) {
    REX_STORE_U32(copy + kDepthCopyTexture + i, i == 36 ? (height * 16 / 9 - 1) | (height - 1) << 13 : REX_LOAD_U32(inside + i));
  }
  texture.u64 = copy;
}
REX_MIDASM_AT(ParticleDepth, 0x824599D8, before, r3, r3);

// The 3D picture and what follows it.
REX_EXTERN(__imp__sub_82293F30);
REX_HOOK_RAW(sub_82293F30) {
  __imp__sub_82293F30(ctx, base);
  if (g_scene_size != 0) REX_STORE_U32(std::exchange(g_scene_size, 0), 1279 | 719 << 13);
}

// SetViewport(device, viewport)
REX_EXTERN(__imp__sub_821C6538);
REX_HOOK_RAW(sub_821C6538) {
  const u32 viewport = ctx.r4.u32;
  if (!g_is_dark_edge) return __imp__sub_821C6538(ctx, base);
  // A copy on the stack, as the game's own can be a constant: left, top, width, height, and two depths, where 1 is the front.
  ctx.r1.u64 = ctx.r1.u32 - 128;
  ctx.r4.u64 = ctx.r1.u32 + 96;
  for (u32 i = 0; i < 24; i += 4) REX_STORE_U32(ctx.r4.u32 + i, i < 16 ? REX_LOAD_U32(viewport + i) : std::bit_cast<u32>(1.0f));
  __imp__sub_821C6538(ctx, base);
  ctx.r1.u64 = ctx.r1.u32 + 128;
}

// Draws the objects in the mirror, one job of the renderer.
REX_EXTERN(__imp__sub_82408960);
REX_HOOK_RAW(sub_82408960) {
  static shift2::Turns turns;
  if (turns.IsNext(g_mirrors.value.load(std::memory_order_relaxed))) __imp__sub_82408960(ctx, base);
}

// Draws one Flash film: (film, flags, view). Those with a picture of their own at +592 are the gauges in the car and the
// parts of the display that turn with it. They are drawn in every frame, and one that is passed over keeps its last picture.
// They take turns, so that no frame has all of them, and the first drawing always counts.
REX_EXTERN(__imp__sub_829434E8);
REX_HOOK_RAW(sub_829434E8) {
  const u32 film = ctx.r3.u32;
  const u32 picture = REX_LOAD_U32(film + 592);
  if (picture != 0) {
    static thread_local std::unordered_map<u32, shift2::Turns> turns;
    const auto [of_this, is_new] = turns.try_emplace(picture, shift2::Turns{u32(turns.size())});
    if (!of_this->second.IsNext(g_gauges.value.load(std::memory_order_relaxed)) && !is_new) return;
  }
  __imp__sub_829434E8(ctx, base);
}

// Draws the blur at speed. The game's own answer for "nothing to blur" is 0.
REX_EXTERN(__imp__sub_829E0078);
REX_HOOK_RAW(sub_829E0078) {
  if (g_race_blur.value.load(std::memory_order_relaxed) == 0) {
    ctx.r3.u64 = 0;
    return;
  }
  __imp__sub_829E0078(ctx, base);
}

// Its copies of the finished picture, one whole and one of half the size, which the game makes as large as the 3D picture.
REX_MIDASM_HOOK(BlurCopySize, (PPCRegister & width, PPCRegister& height)) {
  width.u64 = kGameHeight * 16 / 9;
  height.u64 = kGameHeight;
}
REX_MIDASM_AT(BlurCopySize, 0x829E40C4, before, r9, r7);
REX_MIDASM_AT(BlurCopySize, 0x829E41E8, before, r9, r8);

// The shadow maps' size, width at +1220 and height at +1222, from which the game works out all else about them. Later in
// the frame it keeps other pictures in the same 16 MB and checks that they fit. So the four maps, which are the layers of
// one texture (+4032), get as many layers more as they need to fill it, and the texture is then called four high again.
REX_MIDASM_HOOK(ShadowSize, (rex::be_u16* shadows)) {
  const u16 size = u16(g_shadow_size.value.load());
  shadows[1220 / 2] = size;
  shadows[1222 / 2] = size;
}
REX_MIDASM_AT(ShadowSize, 0x82A07DD4, after, r31);
REX_MIDASM_HOOK(ShadowLayers, (PPCRegister& layers)) {
  const u32 size = u32(g_shadow_size.value.load());
  if (size < 1024) layers.u64 = (4 * 1024 * 1024 + size * size - 1) / (size * size);
}
REX_MIDASM_AT(ShadowLayers, 0x82A07F48, before, r6);
REX_MIDASM_HOOK(ShadowsMade, (u8* shadows, u32 shadows_there)) {
  if (g_shadow_size.value.load() >= 1024) return;
  u8* base = shadows - shadows_there;
  const u32 texture = REX_LOAD_U32(REX_LOAD_U32(shadows_there + 4032) + 56);
  REX_STORE_U32(texture + 36, (REX_LOAD_U32(texture + 36) & 0x03FFFFFF) | (4 - 1) << 26);
}
REX_MIDASM_AT(ShadowsMade, 0x82A08074, after, r31, r31);

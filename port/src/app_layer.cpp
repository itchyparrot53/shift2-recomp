#include "app_layer.h"

#include <algorithm>
#include <chrono>
#include <cstdlib>
#include <mutex>

#include <rex/kernel/object/notification_broadcaster.h>
#include <rex/logging/log_category.h>
#include <rex/ppc/hook.h>
#include <rex/settings_registry.h>

#include "generated/default/shift2_funcs.h"

#ifdef SHIFT2_HAS_SAVINGS
#include "savings.h"
#endif

namespace shift2 {
namespace {

using Clock = std::chrono::steady_clock;

// A tap can be shorter than a frame. The game sees each press for at least this long.
constexpr auto kShortestPress = std::chrono::milliseconds(90);
constexpr rex::kernel::XNotificationID kSystemMenu = 0x9;  // XN_SYS_UI: the console's own menu opened or closed

std::mutex g_lock;
rex::hid::PadState g_touch;
u16 g_pressed = 0;  // buttons that went down not long ago
Clock::time_point g_pressed_at;
bool g_is_menu_open = false;
u32 g_changes = 0;
int g_limit = -1;  // not read yet

i16 Stronger(i16 a, i16 b) { return std::abs(int(a)) >= std::abs(int(b)) ? a : b; }

}  // namespace

void SetTouch(const rex::hid::PadState& state) {
  std::lock_guard guard(g_lock);
  if (const u16 fresh = state.buttons & ~g_touch.buttons) {
    const auto now = Clock::now();
    g_pressed = now - g_pressed_at < kShortestPress ? g_pressed | fresh : fresh;
    g_pressed_at = now;
  }
  g_touch = state;
  ++g_changes;
}

void SetMenuOpen(bool is_open) {
  {
    std::lock_guard guard(g_lock);
    if (g_is_menu_open == is_open) return;
    g_is_menu_open = is_open;
    g_touch = {};
    g_pressed = 0;
    ++g_changes;
  }
  REXLOG_INFO("app: the menu {}", is_open ? "opened" : "closed");
  if (auto* notifier = REX_INTERFACE(rex::kernel::INotificationBroadcaster)) {
    notifier->BroadcastNotification(kSystemMenu, is_open);
  }
}

bool ChangeSetting(std::string_view name, const std::string& value) {
  if (name == "max_fps") {
    std::lock_guard guard(g_lock);
    g_limit = std::atoi(value.c_str());
#ifdef SHIFT2_HAS_SAVINGS
  } else if (ChangeSaving(name, value)) {
    // done
#endif
  } else if (const auto done = REX_SETTINGS().SetText(name, value); !done) {
    REXLOG_WARN("app: {} stays as it is: {}", name, done.error().message);
    return false;
  }
  REXLOG_INFO("app: {} is {}", name, value);
  return true;
}

int FrameLimit() {
  std::lock_guard guard(g_lock);
  if (g_limit < 0) {
    const char* text = std::getenv("SHIFT2_MAX_FPS");
    g_limit = text ? std::atoi(text) : 0;
  }
  return g_limit;
}

void AddTouch(u8* base, u32 user, u32 state) {
  if (user != 0 || !state) return;
  std::lock_guard guard(g_lock);
  // The number that tells the game that something changed.
  REX_STORE_U32(state, REX_LOAD_U32(state) + g_changes);
  if (g_is_menu_open) {
    for (u32 at = 4; at < 16; at += 4) REX_STORE_U32(state + at, 0);
    return;
  }
  u16 buttons = REX_LOAD_U16(state + 4) | g_touch.buttons;
  if (g_pressed) {
    if (Clock::now() - g_pressed_at < kShortestPress) {
      buttons |= g_pressed;
    } else {
      g_pressed = 0;
      ++g_changes;
    }
  }
  REX_STORE_U16(state + 4, buttons);
  REX_STORE_U8(state + 6, static_cast<u8>(std::max<int>(REX_LOAD_U8(state + 6), g_touch.left_trigger)));
  REX_STORE_U8(state + 7, static_cast<u8>(std::max<int>(REX_LOAD_U8(state + 7), g_touch.right_trigger)));
  const i16 sticks[] = {g_touch.thumb_lx, g_touch.thumb_ly, g_touch.thumb_rx, g_touch.thumb_ry};
  for (u32 i = 0; i < 4; ++i) {
    const u32 at = state + 8 + i * 2;
    REX_STORE_U16(at, static_cast<u16>(Stronger(static_cast<i16>(REX_LOAD_U16(at)), sticks[i])));
  }
}

}  // namespace shift2

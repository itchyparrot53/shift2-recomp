// Cheats that work while the game runs. SHIFT2_CHEATS holds their names, with commas, until the app changes them.
//
// The game asks for its developers' start options by name, 61 in all. In the shop version the answer is always no.
// EVENTS answers yes to the one that opens every event of the career.

#include "cheats.h"

#include <cstdlib>
#include <mutex>
#include <string>
#include <string_view>

#include <rex/logging/log_category.h>
#include <rex/ppc/hook.h>

#include "generated/default/shift2_funcs.h"

namespace {

constexpr u32 kUnlockAllMissions = 0x820160D8;  // "Campaign_UnlockAllMissions"

std::mutex g_lock;
std::string g_cheats;  // ",EVENTS,"
bool g_is_read = false;

bool IsOn(std::string_view name) {
  std::lock_guard guard(g_lock);
  if (!g_is_read) {
    const char* text = std::getenv("SHIFT2_CHEATS");
    g_cheats = std::string(",") + (text ? text : "") + ",";
    g_is_read = true;
  }
  return g_cheats.find("," + std::string(name) + ",") != std::string::npos;
}

}  // namespace

void shift2::SetCheats(const std::string& names) {
  std::lock_guard guard(g_lock);
  g_cheats = "," + names + ",";
  g_is_read = true;
}

// (name of a start option) -> whether it was given
REX_EXTERN(__imp__sub_82A96390);
REX_HOOK_RAW(sub_82A96390) {
  const u32 name = ctx.r3.u32;
  __imp__sub_82A96390(ctx, base);
  if (name == kUnlockAllMissions && IsOn("EVENTS")) {
    REXLOG_INFO("app: cheat EVENTS: every event of the career is open");
    ctx.r3.u64 = 1;
  }
}

#pragma once

#include <chrono>
#include <string>
#include <string_view>

#include <rex/types.h>

// Parts of the picture that the game may draw smaller or less often, for phones. All are off unless a variable or
// ChangeSetting() asks for them. Each has a variable for the start; those marked "live" can also change in a race.
//   SHIFT2_MIRRORS=N       live, "game.mirrors": draw the mirror every Nth frame, 0 never. The game's own is 1.
//                          Nothing waits longer than 30 ms for its turn, so at 30 frames a second all are drawn in each.
//   SHIFT2_REFLECTIONS=N   live, "game.reflections": the same for what shines in the cars.
//   SHIFT2_GAUGES=N        live, "game.gauges": the same for the gauges, the map and the other parts of the display in a race.
//   SHIFT2_RACE_BLUR=0     live, "game.race_blur": no blur at speed.
//   SHIFT2_SHADOW_SIZE=N   columns and lines of each shadow map, from the next loading screen on. The game's own is 1024.
//   SHIFT2_SCENE_HEIGHT=N  lines of the 3D picture, 720 or fewer, in one strip and without the console's edge smoothing.
//                          The display over it keeps 720. 0 leaves the game's own way.
namespace shift2 {

/** How many times as wide as high the picture is shown, 16:9 or more. SHIFT2_SHAPE has it in thousandths. */
float PictureShape();

/** Lines of the 3D picture, or 0 for the game's own way to draw it. */
int SceneHeight();

/** Changes one of the live settings above. @return False if the name is none of them. */
bool ChangeSaving(std::string_view name, const std::string& value);

/** The turns of one thing that is drawn every Nth time. */
struct Turns {
  using Clock = std::chrono::steady_clock;
  u32 count = 0;
  Clock::time_point last;

  /** Whether to draw it now. It never waits longer than it did on the console, which drew everything 30 times a second. */
  bool IsNext(int nth);
};

/** How often to draw what the cars reflect, for phone_waits.cpp, which draws it a side at a time. */
int ReflectionTurns();

}  // namespace shift2

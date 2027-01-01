# shift2 - ReXGlue Recompiled Project
cmake_minimum_required(VERSION 3.25)
project(shift2 LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 23)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

if (REXSDK_DIR)
  add_subdirectory("${REXSDK_DIR}" rexglue-sdk)
else ()
  find_package(rexglue 0.16.1 REQUIRED CONFIG)
endif ()
rexglue_project(shift2 OUTPUT_DIR generated/default)

# Host sources. OBJECT and never STATIC, an archive drops the REX_EXPORT symbols.
# phone_waits.cpp: waits that sleep. Only the engine in tools/rexglue (the phone build and its PC test build) gets it.
set(SHIFT2_SOURCES src/test_pad.cpp src/app_layer.cpp src/scratch_drive.cpp src/cheats.cpp)
if (REXSDK_DIR)
  list(APPEND SHIFT2_SOURCES src/phone_waits.cpp src/race_report.cpp src/savings.cpp)
endif ()
if (ANDROID)
  list(APPEND SHIFT2_SOURCES src/android_glue.cpp)
endif ()
add_library(shift2_common OBJECT ${SHIFT2_SOURCES})
rexglue_setup_host_library(shift2_common)
if (REXSDK_DIR)
  target_compile_definitions(shift2_common PRIVATE SHIFT2_HAS_SAVINGS)
endif ()

if (ANDROID)
  # An Android app loads the program as a library (scripts/build-apk.ps1 packs it).
  add_library(shift2 SHARED src/main.cpp)
elseif (WIN32)
  add_executable(shift2 WIN32 src/main.cpp)
else ()
  add_executable(shift2 src/main.cpp)
endif ()
rexglue_setup_target(shift2)
target_link_libraries(shift2 PRIVATE shift2_common)

if (ANDROID)
  # Every call between two functions of the game went through a table that another library could change. None does.
  target_link_options(shift2 PRIVATE -Wl,-Bsymbolic-functions)
  # The game's code keeps no buffers on the host's stack to protect.
  target_compile_options(shift2_recompiled PRIVATE -fno-stack-protector -U_FORTIFY_SOURCE $<$<STREQUAL:${ANDROID_ABI},arm64-v8a>:-mtune=cortex-a78>)
endif ()

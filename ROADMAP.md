# Roadmap

What we want to improve in Shift 2 Recompiled, with the most important first. The AYN Thor comes first, because it's the only device we have. [Other devices](#other-devices) are at the end, and that's where we need your help.

There are no dates. We make this in our spare time, and some of these ideas may turn out not to work. What's already done is in the [changes](CHANGELOG.md).

## At a glance

On an AYN Thor, with the recommended graphics driver:

| | Now | What we're aiming for |
|---|---|---|
| Race, Low | 30 frames per second | 40 |
| Race, High | About 17 | A steady 30 |
| Race, Medium and Best | Not measured yet | Measured, then improved |
| Heat on Low | Graphics chip at 60 to 75 °C | Cooler at 30 frames per second |
| Memory | Grows with each new track | Levels off |

## 1. Make High fast enough to use

The upscaler from [Untamed Recompiled](https://github.com/itchyparrot53/untamed-recomp) is already in this game. **Cleaner edges** is on by default, and **Detail** can draw 2 or 4 times as many pixels as the console. It looks much better, but it's too slow.

- **Fix the slow copies.** On Low, the game's pictures go straight to where they're needed. On High, every one takes a detour through memory, which uses more than half of the graphics chip's time. If we can take that detour out, High should get close to 30.
- **Measure Medium and Best.** We've only timed Low and High.
- **A speed test that recommends a quality.** Untamed's already does. This one only tells you how fast the game ran.

## 2. Go past 30 frames per second

Races stop at 30 by themselves, as they did on the console. The next version of [our first Shift](https://github.com/itchyparrot53/shift-recomp) gets past that and held 60 in a test on a Thor. We haven't tried it in Shift 2 yet.

- **Try a limit of 40 first.** On Low, a Thor's graphics chip is about 70% busy at 30, so there's some room.
- **60 is a long way off on a Thor.** This game has more to draw than the first one. A faster device may get there sooner.
- **Check that nothing speeds up.** The clock, the physics, the other cars and the replays all have to stay right.

## 3. Less heat

- **Limits of 20 and 25 frames per second.** The first Shift has them. The limits in this game start at 30, so they don't cool anything down in a race.
- **Measure a long session.** The longest we've measured was 16 minutes on Low, with the graphics chip at 64 °C.
- **A resolution below the console's.** Drawing fewer pixels would keep the device cooler, make room for more frames, and help slower devices. The upscaler would make up some of the difference.
- **Settings for shadows, mirrors and reflections.** Turning them down should help. We'll measure each one before we add a switch for it.
- **Temperature on the screen.** The frame rate counter could show the temperature and battery as well.
- **A limit that looks after itself.** When the device gets hot, the app could lower the frame rate a little before Android slows everything down.

## 4. Known problems

- **Bright flashes.** Now and then a single frame is too bright, mostly at the edges. We've seen it 4 to 19 times in the first 50 seconds of a race. We know which part of the picture goes missing, but not why.
- **The built-in driver shows races as a black picture on a Thor.** The recommended driver fixes it. We'd like to find the cause, because it may affect other devices too.
- **Memory.** The game uses about 65 to 105 MB more with each new track. We want to know whether it levels off when you go back to a track you've already driven.

## 5. More to do in the game

- **Use the Thor's second screen.** The menu, the frame rate and the temperature could go there, so they don't cover the game. We haven't started on this.
- **Tilt to steer,** for playing without a controller.
- **Swap textures.** The app can only use the game's own at the moment. The engine needs a way to change them first.

## 6. Still to be tested

Nobody has played these on a device yet, as far as we know. If you do, [tell us how it went](../../issues/new/choose).

- A whole career
- An hour without a break
- Every track, by day and at night
- Replays
- Restoring a backup

## Other devices

We'd like this to run on more than a Thor. **We can't do that alone, because we don't have the devices.** A report that it doesn't work is just as useful as one that it does.

| Device | What we expect |
|---|---|
| **AYN Thor** (Snapdragon 8 Gen 2) | It works. This is the one we test on, with 16 GB of memory. |
| **The same chip,** such as the AYN Odin 2 or Retroid Pocket 6 | It should run much the same. A player told us Shift 2 works well on a Retroid Pocket 6. |
| **Another Adreno 7xx** | It has a good chance. The speed will be different, and so may the best driver. |
| **Adreno 8xx,** such as the AYN Odin 3 | Not supported yet. A player got one of our games running on a OnePlus Pad 3, with some glitches. [Which driver to try](README.md#which-graphics-driver) |
| **Adreno 6xx or older,** such as the AYN Thor Lite | Not supported yet. We need to know what goes wrong first. [Which driver to try](README.md#which-graphics-driver) |
| **Mali, Xclipse and other graphics** | Not supported. The Turnip drivers are only for Adreno, so the game would have to work with the built-in one. |
| **8 GB of memory or less** | We don't know. We've only tried 16 GB. |
| **Android 12 or older** | The app can't be installed. |

### How you can help

You don't need to write any code. You do need your own disc.

1. **Try it.** Follow the [quick start](README.md#quick-start), and use the driver the app recommends, if it does. Start on **Low**.
2. **If it works,** run the **Speed test** from the menu in the game. Then play for ten minutes or more and see whether it slows down or gets hot.
3. **If it doesn't,** try one other graphics driver, in case that's the cause.
4. **Make a support pack straight away.** On the main screen, press **Game logs**, then **Support pack**. It has the logs we need, and [the guide](docs/guide.md#support-pack) lists what's in it.
5. **Send it to us.** [Open an issue](../../issues/new/choose) and choose **I tried it on my device**, or post in #device-results on [Discord](https://discord.gg/64KWWEbAGR). Drag the zip into your message.

Please tell us:

- **Your device,** with its chip, memory and Android version
- **The graphics driver and quality** you used
- **How far you got.** Did the game build? Did the menu show? Did a race start?
- **What went wrong,** and what you did just before. "Black screen after the loading picture, but I could still hear the engine" tells us far more than "it crashed"
- **Whether it happens every time**
- **A photo or a screenshot,** if the picture looks wrong

**Check the pack before you post it.** Issues are public, and it includes the name and location of your disc image. Never send the disc, the built game or any other game files.

### What happens then

We look for the first thing that failed, and compare it with a log from a Thor. If we can fix it, we'll ask you to try a test version, because we can't check it ourselves. Once somebody has played properly on a device, we'll add it to the list above.

Do you write code? [CONTRIBUTING.md](CONTRIBUTING.md) explains how to build the app and send a change.

## What we won't do

- **Include the game,** or help anyone find it. You'll always need your own disc.
- **Add accounts, adverts or tracking.**
- **Say something works before we've measured it.**

Is something missing? [Tell us your idea](../../issues/new/choose).

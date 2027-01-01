<div align="center">

<img src="docs/brand/readme-hero.webp" width="100%" alt="Shift 2 Recompiled. A dark race car on a wet track at night. Your disc. Your handheld. No emulator." />

![Status](https://img.shields.io/badge/status-early%20version-fecd28?style=for-the-badge&labelColor=1d1d1e)
![CI](https://img.shields.io/github/actions/workflow/status/itchyparrot53/shift2-recomp/ci.yml?branch=main&style=for-the-badge&label=CI&color=fecd28&labelColor=1d1d1e)
![Downloads](https://img.shields.io/github/downloads/itchyparrot53/shift2-recomp/Shift2.apk?displayAssetName=false&style=for-the-badge&label=Downloads&color=fecd28&labelColor=1d1d1e)
![Stars](https://img.shields.io/github/stars/itchyparrot53/shift2-recomp?style=for-the-badge&color=fecd28&labelColor=1d1d1e)
![Runs on Android 13 or newer](https://img.shields.io/badge/Android-13%2B-fecd28?style=for-the-badge&labelColor=1d1d1e&logo=android&logoColor=fecd28)
![Licence](https://img.shields.io/badge/Licence-MIT-fecd28?style=for-the-badge&labelColor=1d1d1e)

**[Website](https://itchyparrot53.github.io/shift2-recomp/)** · **[Download](#download)** · **[Quick start](#quick-start)** ·
**[User guide](docs/guide.md)** · **[How it works](docs/how-it-works.md)** · **[Discord](https://discord.gg/64KWWEbAGR)**

</div>

> [!IMPORTANT]
> **This is a very early version, and we've only tested it on one device:** the AYN Thor Max with 16 GB that it was built on and for. On anything else, please don't expect it to work flawlessly.
>
> **Something not right?** On the app's main screen, press **Game logs**, then **Support pack**. Share that zip on [our Discord](https://discord.gg/64KWWEbAGR), tell us which device you have, and we'll look into it. [What's in the pack?](docs/guide.md#support-pack)

## What is Shift 2 Recompiled?

Shift 2 Recompiled is Need for Speed: Shift 2 Unleashed, the 2011 Xbox 360 game, running as a real Android
app. You give it your own disc, it builds the game on your device in a few
minutes, and then you play. It isn't an emulator.

**There is no game in here.** You need your own disc, as an `.iso` file, and the
game's own title update 2.

<div align="center">
  <img src="docs/images/tour.webp" width="100%" alt="A short tour of the app: Set up the game, find your disc image, Build the game, Play, and the settings." />
  <p><sub>The app, from the first start to Play.</sub></p>
</div>

https://github.com/user-attachments/assets/e027d6d2-dc7e-43a9-acad-77365509aff0

<div align="center">
  <p><sub>A race on an AYN Thor, on Low quality.</sub></p>
</div>

## Download

<div align="center">
  <a href="https://github.com/itchyparrot53/shift2-recomp/releases/latest/download/Shift2.apk"><img src="docs/brand/download-android.webp" width="60%" alt="Download for Android 13 or newer" /></a>
</div>

You bring your own disc and its title update. The app does the rest on your device.

| You need | |
| --- | --- |
| **A device** | Android 13 or newer, and a Snapdragon with Adreno 7xx graphics. We only test on an AYN Thor Max. Other devices may work, but we can't promise it. |
| **A controller** | Built in or Bluetooth. You can also play with buttons on the screen. |
| **Your disc** | *Need for Speed: Shift 2 Unleashed*, the region-free release, as an `.iso` you made yourself. It's about 7.3 GB. |
| **The title update** | Title update 2 (version 0.0.2.4), a 3.6 MB file from your own console. Its name starts with `TU_`. |
| **A graphics driver** | The app offers to download the right one before you play (about 3 MB). With an AYN Thor's built-in driver, races show a black picture. [Other chips may need another one](#which-graphics-driver). |
| **Free space** | Room for the `.iso`, which stays on your device, and about 1.5 GB more while the game builds. |
| **Internet** | Only to get the app and the driver. You can play offline. |

**Only that release and that title update work.** You can [check both on the website](https://itchyparrot53.github.io/shift2-recomp/#check)
before you copy them. We can't help you find game files.

**Need a hand?** [Join us on Discord](https://discord.gg/64KWWEbAGR). You can ask for help, tell us how it
runs on your device, or just have a chat.

**Got a warning?** You probably will, because the app isn't from the Play Store.
[Here's what to press](docs/install.md).

## Quick start

**1. Copy your files.** Put the `.iso` and the title update in Downloads or on
your SD card.

**2. Set up the game.** The app finds both files, or you can choose them yourself. Then
press **Build the game**. That takes about 6 minutes on an AYN Thor, and you only do
it once.

**3. Press Play.** The first time, let the app download the graphics driver it
recommends.

## Which graphics driver?

The driver is the software that runs your device's graphics chip. **Different chips
need different drivers.** With the wrong one, the game can be slow, show glitches or
stay black. To find your chip, look up your device's specifications.

| Graphics chip | For example in | Try first | If that doesn't work |
| --- | --- | --- | --- |
| **Adreno 740** | AYN Thor, AYN Odin 2, Retroid Pocket 6 | StevenMXZ R4. **We tested this one** | StevenMXZ R2 |
| **Other Adreno 7xx** | Snapdragon 8 Gen 1 and 8 Gen 3 | StevenMXZ R4 | StevenMXZ R2 |
| **Adreno 8xx** (not supported yet) | AYN Odin 3, OnePlus Pad 3 | StevenMXZ R4 | [StevenMXZ Gen8 V41](https://github.com/StevenMXZ/Adreno-Tools-Drivers/releases/tag/v27-r4), then the built-in driver |
| **Adreno 6xx** (not supported yet) | AYN Thor Lite, Retroid Pocket 5 | [StevenMXZ R3](https://github.com/StevenMXZ/Adreno-Tools-Drivers/releases/tag/v40) | The built-in driver |
| **Mali, Xclipse and others** (not supported) | Dimensity, Tensor and Exynos phones | The built-in driver | These drivers only work with Adreno |

**Only the Adreno 740 is tested by us.** The rest are places to start, based on other
ports and on what players tell us. New drivers come out all the time, so please do
your own research into what works best on your device, and
[tell us what you find](https://discord.gg/64KWWEbAGR).

- **To change it,** open **Settings** and press the button under **Graphics driver**.
  The app can download R2 and R4 for you.
- **For R3 and Gen8 V41,** download the `.zip` from the links above. Don't unpack it.
  Then press **Add a driver from a .zip file**.
- **Don't use R3 on an Adreno 740.** It drew stripes across the picture.
- **If the game doesn't start,** go back to **Built-in driver**.

## Why Shift 2 Recompiled?

- **It's native.** The game's own program is translated to C++ and compiled for
  your device's processor.
- **It's yours.** It's built from your disc, on your device. The app only ever
  reads the disc.
- **Nothing else to install.** The C++ compiler is inside the app, which is still
  only 48 MB.
- **A sharper picture.** You can draw 2 or 4 times as many pixels as the console did.
- **One quality setting.** Choose Low, Medium, High or Best. A speed test in the
  game shows how fast your device runs it.
- **Past 30 frames per second.** The console stopped at 30. Set the limit to 40, and
  an AYN Thor holds it on Low. You start at 30, which is cooler.
- **A wider view on long screens.** If your screen is longer than 16:9, you see more of
  the track at the sides, and nothing in a race is stretched. It's new, and we haven't
  tried it on a real phone yet.
- **The right driver.** The app recommends one for this game, and you get it with one
  press.
- **A menu over the game.** Change the picture, sound, controls and cheats while
  you play.
- **Cheats.** Every car, unlimited money, a bigger garage, the top driver level and
  all career events, all as switches.
- **Several saves.** Make a copy of your career to play around in, or start a new one.
  Your real career stays as it is.
- **Backups.** Save your progress to one file, then restore it here or on another
  device.
- **Private.** There are no accounts and no tracking. The app only goes online to
  download a driver when you ask, and once a day to look for a newer version. You can
  turn that off.

<div align="center">
  <img src="docs/images/main.webp" alt="The main screen: a large Play button, the disc image, controls, saves, cheats, settings and logs, beside a dark race car on a wet track at night" width="100%" />
</div>

<details>
<summary><strong>More screenshots</strong></summary>

<img src="docs/images/setup.webp" alt="Step 1 of 5: find your disc image" width="100%" />
<img src="docs/images/settings.webp" alt="The settings: quality from Low to Best, and the graphics driver" width="100%" />

</details>

---

<details>
<summary><strong>How well does it run?</strong></summary>

We've tried it on one device, an AYN Thor Max (Snapdragon 8 Gen 2, 16 GB,
Android 13).

| | |
| --- | --- |
| **Low, as you start** | A steady 30 frames per second |
| **Low, with the limit at 40** | A steady 40 |
| **Low, with the limit at 60** | 44 to 50, so a Thor can't hold 60 |
| **High** | About 17 in version 0.1.0 |
| **Medium and Best** | Not measured yet |

Those were races on one device. 44 was a race against eight opponents, and it dropped to
38 for a moment. At 40 the device gets warmer and the battery runs down sooner than at 30.

Low gets there with **Extra speed**. It draws the reflections and gauges less often, with
softer shadows, and leaves out the blur at speed.

Those numbers are with the StevenMXZ Turnip v27.0.0-R4 driver. **With the Thor's
built-in driver, races showed a black picture**, so the app offers to download the
Turnip driver before you play.

A player with a Retroid Pocket 6, which has the same chip, says it works well there too.

The first career event has been finished and saved with the PC build of the same
code. On the Thor, races on four other tracks have been played in one go, and so has a
22 minute session with the limit at 40. The cheats, several saves, the speed test and the
on-screen controls have been tried as well. **Not tested on a device yet:** a long
career, sessions of an hour or more, and restoring a backup.

The game uses more memory each time it loads a new track. After those four races it
was using about 1.8 GB. That's no problem with the Thor's 16 GB, but we don't know
yet how far it climbs in a long session. If it slows down or closes, start it again.

</details>

<details>
<summary><strong>Settings</strong></summary>

| Setting | What it does |
| --- | --- |
| **Quality** | Low, Medium, High or Best. Sets most of the others for you. |
| **Frame rate limit** | 30, 40, 60 or 120. You start at 30, as on the console. A lower limit keeps the device cooler. |
| **Extra speed** | Off, Some or More. Leaves out small things to run faster. |
| **Detail** | 1, 2 or 4 times as many pixels as the console. |
| **Widescreen** | Fills a screen longer than 16:9 and shows more of the track at the sides. |
| **Cleaner edges** | Sharpens edges as the picture is enlarged. It makes almost no difference to speed. |
| **Vivid colours** | A little more contrast and colour than on the console. |
| **Graphics driver** | The built-in one, one you download in the app, or one from a file. The best one for this game is marked. |
| **On-screen controls** | Buttons on the screen, which you can move and resize. |

The [user guide](docs/guide.md) covers the rest.

</details>

<details>
<summary><strong>Cheats</strong></summary>

| Switch | What you get |
| --- | --- |
| **All career events** | Every event in the career, up to GT1 |
| **Unlimited money** | $99,999,999, topped up every time the game starts |
| **Bigger garage** | Room for 200 cars |
| **Every car** | All 102 cars on the disc. Cars from paid packs aren't included |
| **Top driver level** | Driver level 20 |

They take effect the next time you start the game, once it has a save. The app
copies your save first, so you can undo them. They only change the save you're playing,
so you can use them in a copy. [More about cheats](docs/guide.md#cheats)

</details>

<details>
<summary><strong>Is it really not an emulator?</strong></summary>

An emulator reads the console's program while you play and acts it out. Here, that
program is translated once, compiled for your device, and then runs by itself.

Something still has to do the job of the console's system and graphics chip. That's
[ReXGlue](https://github.com/rexglue/rexglue-sdk), which grew out of the emulator
[Xenia](https://xenia.jp). [How it works](docs/how-it-works.md) explains it all.

</details>

<details id="development">
<summary><strong>Development</strong></summary>

You need Windows, [Visual Studio](https://visualstudio.microsoft.com) 2022 or
newer with "C++ Clang tools" and "C++ CMake tools", Git, Python 3.12 and about
40 GB of space. You don't need the disc.

```powershell
git clone https://github.com/itchyparrot53/shift2-recomp.git
cd shift2-recomp
.\scripts\setup.ps1             # the engine and Android's tools, into tools/
.\scripts\build-toolchain.ps1   # the compiler inside the app, about half an hour
.\scripts\build-all.ps1         # the app, in port/out/shift2.apk
```

The project is a C++ engine, a small Java app around it, and the scripts that put
them together. [How it works](docs/how-it-works.md) shows how it fits, and
[Making a release](docs/releasing.md) covers releases.

</details>

---

**Help:** [Installing](docs/install.md) · [User guide](docs/guide.md) ·
**Bugs and ideas:** [Issues](https://github.com/itchyparrot53/shift2-recomp/issues/new/choose) ·
**Security:** [SECURITY.md](SECURITY.md) · **Contributing:**
[CONTRIBUTING.md](CONTRIBUTING.md) · **Changes:** [CHANGELOG.md](CHANGELOG.md) ·
**Roadmap:** [ROADMAP.md](ROADMAP.md) · **AI:** [docs/ai.md](docs/ai.md)

This is still in development, and we've only tried it on one device. The
[roadmap](ROADMAP.md) has what comes next, and how you can help with yours.

## Licence

Our own code is MIT. See [LICENSE](LICENSE). Everything else keeps its own
licence, listed in [THIRD_PARTY.md](THIRD_PARTY.md). None of this gives you any right
to the game.

This is a fan project. It isn't affiliated with or endorsed by Electronic
Arts, Slightly Mad Studios or Microsoft. Need for Speed is a
trademark of its owner.

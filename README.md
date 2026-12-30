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

<div align="center">
  <img src="docs/images/race.webp" width="100%" alt="A race on an AYN Thor: Play is pressed, the cars leave the line, and the player takes the lead from the driver's seat and finishes first." />
  <p><sub>A race on an AYN Thor, on Low quality.</sub></p>
</div>

## Download

<div align="center">
  <a href="https://github.com/itchyparrot53/shift2-recomp/releases/latest/download/Shift2.apk"><img src="docs/brand/download-android.webp" width="60%" alt="Download for Android 13 or newer" /></a>
</div>

You bring your own disc and its title update. The app does the rest on your device.

| You need | |
| --- | --- |
| **A device** | Android 13 or newer, and a Snapdragon with Adreno 7xx graphics. We test on an AYN Thor. Nothing else has been tried. |
| **A controller** | Built in or Bluetooth. You can also play with buttons on the screen. |
| **Your disc** | *Need for Speed: Shift 2 Unleashed*, the region-free release, as an `.iso` you made yourself. It's about 7.3 GB. |
| **The title update** | Title update 2 (version 0.0.2.4), a 3.6 MB file from your own console. Its name starts with `TU_`. |
| **A graphics driver** | The app offers to download the right one before you play (about 3 MB). With an AYN Thor's built-in driver, races show a black picture. |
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
- **The right driver.** The app recommends one for this game, and you get it with one
  press.
- **A menu over the game.** Change the picture, sound, controls and cheats while
  you play.
- **Cheats.** Every car, unlimited money, a bigger garage, the top driver level and
  all career events, all as switches.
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

We've tried it on one device, an AYN Thor (Snapdragon 8 Gen 2, 16 GB,
Android 13).

| | |
| --- | --- |
| **First race, Low** | A steady 30 frames per second, which is as fast as races go |
| **First race, High** | About 17 |
| **Medium and Best** | Not measured yet |

Those numbers are with the StevenMXZ Turnip v27.0.0-R4 driver. **With the Thor's
built-in driver, races showed a black picture**, so the app offers to download the
Turnip driver before you play.

The first career event has been finished and saved with the PC build of the same
code. On the Thor, races on four other tracks have been played in one go, and the
cheats, the speed test and the on-screen controls have been tried. **Not tested on a
device yet:** a long career, long sessions and backups.

The game uses more memory each time it loads a new track. After those four races it
was using about 1.8 GB. That's no problem with the Thor's 16 GB, but we don't know
yet how far it climbs in a long session. If it slows down or closes, start it again.

</details>

<details>
<summary><strong>Settings</strong></summary>

| Setting | What it does |
| --- | --- |
| **Quality** | Low, Medium, High or Best. Sets most of the others for you. |
| **Frame rate limit** | 30, 40, 60 or 120. Races only run at up to 30 anyway, so it makes little difference. |
| **Detail** | 1, 2 or 4 times as many pixels as the console. |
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
copies your save first, so you can undo them. [More about cheats](docs/guide.md#cheats)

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
**AI:** [docs/ai.md](docs/ai.md)

This is still in development, and we've only tried it on one device.

## Licence

Our own code is MIT. See [LICENSE](LICENSE). Everything else keeps its own
licence, listed in [THIRD_PARTY.md](THIRD_PARTY.md). None of this gives you any right
to the game.

This is a fan project. It isn't affiliated with or endorsed by Electronic
Arts, Slightly Mad Studios or Microsoft. Need for Speed is a
trademark of its owner.

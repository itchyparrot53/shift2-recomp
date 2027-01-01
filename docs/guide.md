# User guide

New here? Start with [Installing](install.md).

## Controls

| | |
|---|---|
| Right trigger | Throttle |
| Left trigger | Brake |
| Left stick | Steer |
| Start | Pause |

The game lists the other buttons under **Options**. It always shows Xbox buttons, whatever your controller has on it.

### Without a controller

Choose **Use on-screen controls** in the last step of the setup, or press **Controls** on the main screen.

- **Steer** with your left thumb. The stick appears wherever you touch on the left.
- **Hold two buttons with one thumb** by sliding from one to the other. Slide from Throttle to A and the throttle stays on.
- **Look around** by dragging an empty part of the screen on the right.
- **Move, resize or hide** any button. In the game, open **Menu**, then **Sound and controls**, then **Arrange controls**.

The buttons hide while you're using a controller. Touch the screen to bring them back.

## The menu in the game

Press **Back**, or **Select** and **Start** together. With touch, press **Menu** in the corner. If you can't see it, touch the screen first.

The race pauses while the menu is open. You can change the picture, volume, vibration, controls and cheats there, and exit the game. Most changes show straight away. For the others, the menu tells you and offers **Restart the game**.

## Settings

Changes you make on the main screen take effect the next time you start the game. You can change many of them from the menu while you play.

| Setting | What it does |
|---|---|
| Quality | Low, Medium, High or Best. Sets the others for you, except the frame rate limit and colours. |
| Frame rate limit | 30, 40, 60 or 120. You start at 30, as on the console. Above 30 everything moves more smoothly, but the device gets warmer and the battery runs down sooner. |
| Extra speed | Some draws the reflections and gauges less often, which only helps above 30 frames per second. More also softens the shadows and leaves out the blur at speed. Takes effect the next time you start the game. |
| Detail | Draws 1, 2 or 4 times as many pixels as the console. 2 and 4 look much better but run slower. After a change, the next start takes a minute or two longer. |
| Widescreen | For screens longer than 16:9. [More about it](#widescreen) |
| Cleaner edges | Sharpens edges as the picture is enlarged, instead of just stretching it. It makes almost no difference to speed. |
| Vivid colours | A little more contrast and colour than on the console. |
| Smooth edges | Softens jagged lines. Runs slightly slower. |
| Console edge smoothing | Finer than Smooth edges, but it runs slow and hot on a handheld. |
| Show frame rate | A small counter at the top of the screen. |
| Save memory | Clears graphics the game hasn't used for a while. Leave it on unless you have memory to spare. |
| Fast graphics | Leave it on. Only switch it off if something in the picture looks wrong. |
| Animated main screen | Rain, smoke and lights behind the menu. It stops when the game starts. |
| Menu clicks | A quiet click as you move around the app. It's silent when your device is muted. |

**Too hot?** Choose **Low**, and set **Frame rate limit** to 30.

### Quality

| Quality | Detail | Smooth edges | Extra speed | On an AYN Thor |
|---|---|---|---|---|
| Low | 1 | Off | More | A steady 40 with the limit at 40 |
| Medium | 1 | On | Some | Not measured yet |
| High | 2 | On | Some | About 17 in version 0.1.0 |
| Best | 4 | On | Off | Not measured yet |

A limit of 60 is for faster devices. A Thor made 44 to 50 with it on Low.

### Widescreen

The game was made for 16:9 televisions. If your device has a longer screen, as most phones do, **Widescreen** fills it and shows more of the track at the sides. Nothing in a race is stretched, and you see as much above and below as before.

The app finds out the shape of your screen by itself, and the setting is on from the start. On a 16:9 screen, such as the AYN Thor's, it changes nothing. If you'd rather have the original picture with bars at the sides, switch it off. It takes effect the next time you start the game.

The pictures behind some menus and loading screens are stretched.

**This is new.** We've tried it on a PC, but not on a real phone. If something looks wrong on yours, [tell us](https://discord.gg/64KWWEbAGR), with a screenshot if you can.

### Speed test

1. Start any event and get out on the track.
2. Open the menu in the game and choose **Speed test**, then **Start**.
3. Drive as you normally would for 25 seconds.

It tells you how fast the game ran. Test the other qualities the same way to compare them.

## Graphics driver

The driver is the software that runs your device's graphics chip. On an AYN Thor, races were black with the built-in driver and looked right with a Turnip one. The app offers to download the recommended driver before you play, StevenMXZ Turnip v27.0.0-R4. Other chips may need another one, so see [which one to try](../README.md#which-graphics-driver).

To choose one yourself, open **Settings** and press the button under **Graphics driver**. You can download a Turnip driver with one press, or add one from a `.zip` file. The app gets it from its maker's page. If the game doesn't start with it, go back to **Built-in driver**.

## Cheats

Press **Cheats** on the main screen, or open the menu in the game, and switch on what you want. Cheats take effect the next time you start the game, as long as it has a save. If you're new to the game, start a career first.

| Cheat | What you get | If you switch it off |
|---|---|---|
| All career events | Every event in the career, up to GT1. Some still need a car from the right class. | They lock again |
| Unlimited money | Your cash is topped up to $99,999,999 every time the game starts | You keep whatever is left |
| Bigger garage | Room for 200 cars | It stays in your save |
| Every car | All 102 cars on the disc, in My Cars, with the bigger garage to hold them. Cars from paid packs aren't included. | They stay in your save |
| Top driver level | Driver level 20 | It stays in your save |

**Want to keep your career as it is?** [Make a copy of it](#several-saves) first and use the cheats there. Each save has its own switches.

The app copies your save before the first cheat. **Undo the cheats** puts that copy back, but you lose anything you've played since.

## Updates

Once a day, the app checks GitHub for a newer version and tells you if there is one. It sends nothing about you or your device, and it never installs anything by itself. You can switch this off, or press **Check now**, at the end of **Settings**.

## Support pack

Has something gone wrong? Press **Game logs** on the main screen, then **Support pack**, soon after it happens. It makes one zip file, which you can save to Downloads or share. To ask for help, press **Discord** on the main screen and post it there.

| What's in it | What's not in it |
|---|---|
| Your device, Android version, chip, memory and free space | Your disc, the title update or the built game |
| The app's settings, cheats and last speed test, and how long you've played | Your saves |
| The logs from the last five times you played, and from building the game | Your accounts or any of your other files |
| How the game ended, and what Android recorded about it | |
| The name, location and size of your disc image, and whether the title update is there | |

The app never sends anything on its own. The zip is all plain text, so you can open it and read it first.

## Saves

The game saves automatically to the app's own folder: `Android/data/com.shift2.recomp/files/shift2/user`. Android hides that folder from most file apps, but you can copy it with a computer over USB.

Updating the app keeps your saves. **Uninstalling it deletes them.**

### Several saves

You can keep as many careers side by side as you like. Press **Saves** on the main screen to see them, with the cars and money in each. If the game is running, exit it first.

- **Make a copy** of the one you're playing, to try cheats or anything else without risking it.
- **Start a new career** from the beginning. Your other ones stay in the list.
- **Choose a save** in the list to play, rename, back up or delete it. You can't delete the one you're playing.

The game always saves to the one you're playing. Each save has its own cheats and its own undo.

### Back up and restore

Press **Saves** on the main screen. If the game is running, exit it first.

- **Back up now** saves your progress to one small file, wherever you choose. The app reads it back to check it. With several saves, you can back up one of them or all in one file.
- **Restore a backup** checks the file first. Then you can add it to your list as a save of its own, or let it replace the one you're playing. A backup of all your saves is always added to the list. It works on other devices too.
- **Undo the last restore** puts back the save that was replaced, in case you change your mind.

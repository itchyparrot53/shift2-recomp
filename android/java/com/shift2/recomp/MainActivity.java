package com.shift2.recomp;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.SystemClock;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.time.ZoneId;
import java.util.Locale;

/**
 * The main screen. Left: the one large button, which is Play once the game is set up and the guided
 * setup until then, a line of status and the game's own entries. Right: a card about the chosen
 * entry, then help and settings.
 */
public final class MainActivity extends Activity {
    /** The invite for the apps. It never expires and opens in the help channel. */
    private static final String DISCORD = "https://discord.gg/uNmHA32Hb5";
    private Prefs prefs;
    private SaveList.Save save;
    private boolean severalSaves;
    private Backdrop backdrop;
    private Button play;
    private TextView status;
    private String state = "";
    private Button disc;
    private Button update;
    private Button cheats;
    private Button saves;
    private boolean isDiscLost;
    private boolean isBuilt;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = new Prefs(this);
        backdrop = new Backdrop(this, true);
        // All words stand in the dark left of the car, and the footer on the bar (Backdrop.drawFoot).
        LinearLayout words = Ui.column(this);
        int side = Ui.dp(this, 24);
        words.setPadding(side, Ui.dp(this, 16), 0, 0);
        words.addView(createName());
        words.addView(createTop(), Ui.wide(this, 10));
        LinearLayout columns = Ui.row(this);
        columns.setGravity(Gravity.TOP);
        columns.addView(createLeft(), part(1, 0));
        columns.addView(createRight(), part(1, 14));
        words.addView(columns, Ui.wide(this, 4));
        LinearLayout across = Ui.row(this);
        across.addView(scroll(words), part(0.435f, 0));
        across.addView(new View(this), part(0.565f, 0));
        LinearLayout screen = Ui.column(this);
        screen.addView(across, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1 - Backdrop.FOOT));
        screen.addView(createFooter(), new LinearLayout.LayoutParams(Ui.MATCH, 0, Backdrop.FOOT));
        backdrop.addView(screen, Ui.MATCH, Ui.MATCH);
        Ui.show(this, backdrop);
        play.requestFocus();
    }

    private LinearLayout.LayoutParams part(float weight, float start) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, Ui.MATCH, weight);
        params.setMarginStart(Ui.dp(this, start));
        return params;
    }

    private ScrollView scroll(View content) {
        ScrollView view = new ScrollView(this);
        view.setFocusable(false);
        view.setVerticalScrollBarEnabled(false);
        view.addView(content);
        return view;
    }

    private View createTop() {
        LinearLayout column = Ui.column(this);
        play = Ui.primary(this, "", this::pressPlay);
        play.setOnFocusChangeListener((view, focused) -> {
            if (focused) {
                status.setText(state);
            }
        });
        column.addView(play, Ui.wide(this, 0));
        // What the game's state is, or what the chosen entry does. Always the same room, so that nothing below moves: longer words get smaller.
        status = Ui.text(this, "", 13, Ui.TEXT);
        status.setAutoSizeTextTypeUniformWithConfiguration(10, 14, 1, TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams room = new LinearLayout.LayoutParams(Ui.MATCH, Ui.dp(this, 58));
        room.topMargin = Ui.dp(this, 8);
        column.addView(status, room);
        return column;
    }

    private View createLeft() {
        LinearLayout column = Ui.column(this);
        column.addView(Ui.label(this, "Your game"), Ui.wide(this, 0));
        disc = addEntry(column, "Disc image", "", () -> open(SetupActivity.class));
        addEntry(column, "Controls",
                "Right trigger to accelerate, left trigger to brake, left stick to steer. No controller? Press for on-screen controls. In the "
                        + "game, Back or Select and Start together opens the menu.",
                () -> startActivity(new Intent(this, SetupActivity.class).putExtra(SetupActivity.CONTROLS, true)));
        saves = addEntry(column, "Saves", "", () -> open(SavesActivity.class));
        cheats = addEntry(column, "Cheats", "Every car, unlimited money, a bigger garage, top driver level and all career events.",
                () -> open(CheatsActivity.class));
        return column;
    }

    private View createRight() {
        LinearLayout column = Ui.column(this);
        column.addView(Ui.label(this, "Help and settings"), Ui.wide(this, 0));
        addEntry(column, "Settings", "Quality, picture, graphics driver, sound and controls. Changes take effect the next time you start the game.",
                () -> open(SettingsActivity.class));
        addEntry(column, "Game logs", "The log from the last time you played, and the support pack: one zip to send if something goes wrong.",
                () -> open(LogActivity.class));
        addEntry(column, "Discord", "Need a hand, found a bug or just fancy a chat? Join us on Discord. It opens in the Discord app or your browser.",
                () -> Updates.open(this, DISCORD));
        update = addEntry(column, "Update", "", () -> Updates.recommend(this, Updates.newer(this, prefs)));
        addEntry(column, "Licences", "Whose work is in this app, and the licences it comes under.", () -> open(LicencesActivity.class));
        return column;
    }

    /** The app's name in letters of its own. */
    private View createName() {
        LinearLayout row = Ui.row(this);
        ImageView name = new ImageView(this);
        name.setImageResource(R.drawable.logo);
        name.setAdjustViewBounds(true);
        name.setContentDescription("Shift 2 Recompiled");
        name.setAccessibilityHeading(true);
        row.addView(name, new LinearLayout.LayoutParams(Ui.WRAP, Ui.dp(this, 48)));
        return row;
    }

    /** A sunk field with the device, as the game has one for level and cash, then what the button does. Below it, the rubber. */
    private View createFooter() {
        LinearLayout row = Ui.row(this);
        int side = Ui.dp(this, 24);
        row.setPadding(side, 0, side, 0);
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        getSystemService(ActivityManager.class).getMemoryInfo(memory);
        String device = String.format(Locale.ROOT, "%s%s · Android %s · %d GB · Version %s\nUnofficial. Not affiliated with Electronic Arts or Microsoft.",
                Build.MODEL.startsWith(Build.MANUFACTURER) ? "" : Build.MANUFACTURER + " ", Build.MODEL, Build.VERSION.RELEASE, Math.round(memory.totalMem / 1e9), Updates.installed(this));
        TextView field = Ui.text(this, device, 11, Ui.QUIET);
        field.setGravity(Gravity.CENTER_VERTICAL);
        field.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        GradientDrawable sunk = new GradientDrawable();
        sunk.setColor(0xFF07080A);
        sunk.setCornerRadius(Ui.dp(this, 5));
        field.setBackground(sunk);
        LinearLayout.LayoutParams low = new LinearLayout.LayoutParams(Ui.WRAP, Ui.MATCH);
        low.topMargin = Ui.dp(this, 4);
        low.bottomMargin = Ui.dp(this, 4);
        row.addView(field, low);
        row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        row.addView(Ui.hint(this, "B", "Quit", this::finishAndRemoveTask));
        row.addView(Ui.hint(this, "A", "Select", null));
        LinearLayout foot = Ui.column(this);
        foot.addView(row, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1 - Backdrop.RUBBER));
        foot.addView(new View(this), new LinearLayout.LayoutParams(Ui.MATCH, 0, Backdrop.RUBBER));
        return foot;
    }

    /** An entry tells about itself in the card when it is chosen, and does its action when it is pressed. */
    private Button addEntry(LinearLayout column, String name, String about, Runnable action) {
        Button entry = Ui.entry(this, name, () -> { });
        entry.setTag(about);
        entry.setOnClickListener(view -> {
            Clicks.press(this);
            status.setText((String) view.getTag());
            if (action != null) {
                action.run();
            }
        });
        entry.setOnFocusChangeListener((view, focused) -> {
            if (focused) {
                status.setText((String) view.getTag());
            }
        });
        column.addView(entry, Ui.wide(this, 4));
        return entry;
    }

    private void open(Class<? extends Activity> screen) {
        startActivity(new Intent(this, screen));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // The game's menu may have changed settings.
        prefs = new Prefs(this);
        BuildService.watch(this::refresh);
        refresh();
        considerLastRun();
        restartGame();
        showUpdate();
        Updates.lookNowAndThen(this, prefs, this::showUpdate);
    }

    /** An entry for as long as there is a newer version, and one question for each. */
    private void showUpdate() {
        String newer = Updates.newer(this, prefs);
        update.setVisibility(newer == null ? View.GONE : View.VISIBLE);
        if (newer != null) {
            update.setText("Update to " + newer);
            update.setTag("Version " + newer + " is out. You have " + Updates.installed(this) + ". Press to download it.");
            if (!Prefs.restartMark(this).exists() && !Prefs.isGameRunning(this) && prefs.mayAskOnce("update " + newer)) {
                Updates.recommend(this, newer);
            }
        }
    }

    /** Starts the game again if its menu asked for that, once the last one is gone. */
    private void restartGame() {
        if (Prefs.restartMark(this).exists() && !Prefs.isGameRunning(this)) {
            Prefs.restartMark(this).delete();
            if (isBuilt && prefs.isReady() && !isDiscLost && !BuildService.isRunning()) {
                startGame();
            } else {
                pressPlay();
            }
        } else if (Prefs.restartMark(this).exists()) {
            play.postDelayed(this::restartGame, 200);
        }
    }

    @Override
    protected void onPause() {
        BuildService.watch(null);
        backdrop.setMoving(false, prefs.isOn(Prefs.MOVING));
        super.onPause();
    }

    /** The build makes the device warm enough. */
    private void moveBackdrop() {
        backdrop.setMoving(!BuildService.isRunning(), prefs.isOn(Prefs.MOVING));
    }

    private void refresh() {
        boolean ready = prefs.isReady();
        isDiscLost = ready && !prefs.canOpenDisc();
        isBuilt = GameBuild.library(this) != null;
        String name = prefs.discName();
        findSave();
        if (!hasGraphics()) {
            play.setText("NOT SUPPORTED");
            play.setEnabled(false);
            state = "The game needs Vulkan 1.1, which this device's graphics chip doesn't support.";
        } else if (isDiscLost) {
            play.setText("FIND YOUR DISC IMAGE");
            // A path came from the search, which had the access to all files.
            state = !prefs.disc().startsWith("content:") && !Environment.isExternalStorageManager()
                    ? "The app can no longer read " + name + ". Press the button to allow access to files again, or choose the file yourself."
                    : name + " isn't where it was. Put it back, or press the button to find it again.";
        } else if (ready && BuildService.isRunning()) {
            GameBuild.Progress now = BuildService.progress();
            play.setText("BUILDING…");
            state = "Building the game for this device" + (now == null ? ". " : ": " + now.percent + "%. ") + "You can use your device for "
                    + "other things while it builds.";
        } else if (ready && !isBuilt) {
            play.setText("BUILD THE GAME");
            state = "This version of the app needs to build the game from your disc. It takes a few minutes and only happens once.";
        } else if (ready) {
            play.setText("PLAY");
            state = tellPlayed(name);
        } else {
            play.setText("SET UP THE GAME");
            state = "There's no game in this app, so you need two files of your own: the .iso of your disc and title update 2. Setup takes five "
                    + "short steps.";
        }
        saves.setTag(tellSaves());
        disc.setVisibility(ready ? View.VISIBLE : View.GONE);
        cheats.setVisibility(ready ? View.VISIBLE : View.GONE);
        disc.setTag("The game plays from " + name + ". Leave the file where it is. Press to choose another one or to check it again.");
        status.setText(state);
        moveBackdrop();
    }

    /** Which of the saves is being played, for when there are several. */
    private void findSave() {
        save = null;
        severalSaves = false;
        try {
            SaveList list = Prefs.saveList(this);
            save = list.playing();
            severalSaves = list.list().size() > 1;
        } catch (IOException e) {
            Log.w("shift2", "the list of saves is not in order", e);
        }
    }

    private String tellPlayed(String name) {
        String from = (severalSaves ? "Save: " + save.name + ". " : "") + "Playing from " + name + ".";
        Played played = Prefs.played(this);
        if (!played.isKnown() || Prefs.isGameRunning(this)) {
            return "Ready. " + from;
        }
        return "Last played " + played.when(System.currentTimeMillis(), ZoneId.systemDefault()) + ", " + played.length() + " in total.\n"
                + (played.isEnded() ? from : "The game closed unexpectedly last time. See Game logs.");
    }

    private String tellSaves() {
        long now = System.currentTimeMillis();
        long saved = Prefs.saves(this).lastSaved();
        if (saved == 0) {
            return severalSaves ? "You're playing " + save.name + ", which has no save yet. Press to choose another one."
                    : "The game saves automatically. There's no save yet. Press to restore one from a backup.";
        }
        long backup = prefs.lastBackup(save == null ? SaveList.FIRST : save.id);
        return (severalSaves ? "You're playing " + save.name + ". " : "") + "Last saved " + Played.day(saved, now, ZoneId.systemDefault()) + ". " + (backup == 0 ? "There's no backup yet, and uninstalling the "
                + "app would delete your career. Press to make one."
                : "Last backup " + Played.day(backup, now, ZoneId.systemDefault()) + (backup < saved ? ", so your save is newer." : ".") + " Press for copies, new careers and backups.");
    }

    private boolean hasGraphics() {
        return getPackageManager().hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION, 0x401000);
    }

    private void pressPlay() {
        if (prefs.isReady() && !isDiscLost) {
            if (isBuilt && !BuildService.isRunning()) {
                if (prefs.driver().isEmpty() && Drivers.recommended() != null) {
                    askForDriver(Drivers.recommended());
                } else {
                    startGame();
                }
            } else {
                startActivity(new Intent(this, SetupActivity.class).putExtra(SetupActivity.BUILD, true));
            }
        } else {
            open(SetupActivity.class);
        }
    }

    private void startGame() {
        // A look at the brake lights and flames on the way.
        backdrop.brake();
        new Thread(() -> {
            long begun = SystemClock.uptimeMillis();
            String problem = null;
            if (!Prefs.isGameRunning(this)) {
                try {
                    // The game must not find half of one save and half of another.
                    Prefs.saveList(this).recover();
                    problem = new Cheats(this).prepare();
                } catch (IOException e) {
                    Log.w("shift2", "the saves could not be put in order", e);
                    runOnUiThread(() -> Ui.ask(this, "The game wasn't started", "Choosing another save was interrupted, and the app couldn't finish it. Both saves "
                            + "are still there. Check that there's enough free storage, restart your device and try again.", new Ui.Answer("Close", null)));
                    return;
                }
            }
            String told = problem;
            runOnUiThread(() -> {
                if (told != null) {
                    Toast.makeText(this, told, Toast.LENGTH_LONG).show();
                }
                play.postDelayed(() -> startActivity(new Intent(this, GameActivity.class)), Math.max(0, 320 - (SystemClock.uptimeMillis() - begun)));
            });
        }, "cheats").start();
    }

    /** Asked at each start with the phone's own driver, as nobody can race with a black picture. */
    private void askForDriver(Drivers.Offer best) {
        boolean isHere = Drivers.library(this, best.id) != null;
        Ui.Answer take = new Ui.Answer(isHere ? "Use " + best.name : "Download " + best.name + " (about 3 MB)", () -> {
            if (isHere) {
                prefs.setDriver(best.id);
                startGame();
            } else {
                startActivity(new Intent(this, DriverActivity.class).putExtra(DriverActivity.GET, true));
            }
        });
        Ui.ask(this, "Use a different graphics driver?", "With this device's built-in graphics driver, races can show a black picture. This free "
                + "driver, downloaded from its maker, fixes that. Only this app uses it, and nothing else on your device changes.", take, new Ui.Answer("Play without it", this::startGame), new Ui.Answer("Cancel", null));
    }

    /** Says so when the game went away without being asked to. */
    private void considerLastRun() {
        if (!Prefs.runMark(this).exists() || Prefs.isGameRunning(this)) {
            return;
        }
        Prefs.runMark(this).delete();
        Ui.Answer pack = new Ui.Answer("Make a support pack", () -> open(SupportActivity.class));
        Ui.Answer driver = new Ui.Answer("Switch to the built-in driver", () -> prefs.setDriver(Drivers.SYSTEM));
        Ui.Answer close = new Ui.Answer("Close", null);
        String sentence = "Your last save is still there. If you report the problem, attach a support pack so we can see what happened.";
        if (prefs.driver().isEmpty()) {
            Ui.ask(this, "The game closed unexpectedly", sentence, pack, close);
        } else {
            Ui.ask(this, "The game closed unexpectedly", sentence, pack, driver, close);
        }
    }
}

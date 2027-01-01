package com.shift2.recomp;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Only settings that change something, each with one plain sentence. */
public final class SettingsActivity extends Activity {
    private Prefs prefs;
    private LinearLayout page;
    /** What a ready made quality changes on the page. */
    private final Map<String, Switch> switches = new HashMap<>();
    private final List<Runnable> marks = new ArrayList<>();
    private Runnable showQuality;
    private Button driver;
    private TextView driverText;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = new Prefs(this);
        page = Ui.column(this);
        int side = Ui.dp(this, 32);
        page.setPadding(side, Ui.dp(this, 20), side, Ui.dp(this, 20));
        page.addView(Ui.heading(this, "Settings"));
        page.addView(Ui.text(this, "Changes take effect the next time you start the game. You can also change many of them while you play: press "
                + "Back, or Select and Start together, to open the menu.", 14, Ui.TEXT), Ui.wide(this, 4));

        addGroup("Quality");
        addQuality();
        addGroup("Graphics driver");
        driver = Ui.secondary(this, "", () -> startActivity(new Intent(this, DriverActivity.class)));
        page.addView(driver, Ui.wide(this, 6));
        driverText = Ui.text(this, "", 13, Ui.QUIET);
        page.addView(driverText, Ui.wide(this, 6));
        addGroup("Picture");
        addNumbers("Frame rate limit", "A lower limit keeps the device cooler and makes the battery last longer.",
                Prefs.LIMITS, prefs::limit, prefs::setLimit);
        addNumbers("Detail", "Draws 1, 2 or 4 times as many pixels as the console. 2 and 4 look much better but run slower. After a change, the "
                + "next start takes longer and the screen can stay black for a minute or two.", Prefs.DETAILS, prefs::detail, value -> {
                    prefs.setDetail(value);
                    showQuality.run();
                });
        addChoices("Extra speed", Prefs.SAVINGS_HINT, Prefs.SAVINGS, prefs::saving, value -> {
            prefs.setSaving(value);
            showQuality.run();
        });
        addSwitch(Prefs.WIDE, "Widescreen", prefs.wideHint());
        addSwitch(Prefs.UPSCALE, "Cleaner edges", "Sharpens edges as the picture is enlarged, instead of just stretching it. It "
                + "makes almost no difference to speed.");
        addSwitch(Prefs.VIVID, "Vivid colours", "A little more contrast and colour than on the console.");
        addSwitch(Prefs.SMOOTH_EDGES, "Smooth edges", "Softens jagged lines. Runs slightly slower.");
        addSwitch(Prefs.SHARP, "Console edge smoothing", "Finer than Smooth edges, but it runs slow and hot on a handheld.");
        addSwitch(Prefs.FRAME_RATE, "Show frame rate", "A small counter at the top of the screen.");
        addSwitch(Prefs.SAVE_MEMORY, "Save memory",
                "Clears graphics the game hasn't used for a while. Leave this on unless you have memory to spare.");
        addSwitch(Prefs.FAST, "Fast graphics", "Leave this on. Only switch it off if something in the picture looks wrong.");
        addGroup("Sound");
        addVolume();
        addGroup("Controls");
        addSwitch(Prefs.TOUCH, "On-screen controls", "Buttons on the screen, so you can play without a controller. They hide while you're using "
                + "one. You can move and resize them from the menu in the game.");
        addSwitch(Prefs.VIBRATION, "Vibration", "Rumble, if your controller has it.");
        addGroup("This app");
        addSwitch(Prefs.MOVING, "Animated main screen", "Rain, smoke and lights behind the menu. It stops when the game starts, so it won't slow "
                + "anything down.");
        addSwitch(Prefs.CLICKS, "Menu clicks", "A quiet click as you move around the app. It's silent when your device is muted.");
        addGroup("Updates");
        addSwitch(Prefs.UPDATES, "Check for updates", "Once a day, the app checks GitHub for a newer version and tells you if there is one. It "
                + "sends nothing about you or your device.");
        Button look = Ui.secondary(this, "Check now", () -> { });
        look.setOnClickListener(view -> {
            look.setText("Checking…");
            look.setEnabled(false);
            Updates.look(this, prefs, isFound -> {
                String newer = Updates.newer(this, prefs);
                look.setEnabled(true);
                look.setText(!isFound ? "Couldn't connect. Check you're online, then press to try again" : newer == null ? "You're up to date" : "Download "
                        + "version " + newer);
                if (isFound && newer != null) {
                    Updates.recommend(this, newer);
                }
            });
        });
        page.addView(look, Ui.wide(this, 8));
        page.addView(Ui.secondary(this, "Back", this::finish), Ui.wide(this, 20));

        ScrollView scroll = new ScrollView(this);
        scroll.setFocusable(false);
        scroll.addView(page);
        Ui.showPage(this, scroll);
    }

    /** The page of the drivers may have changed it. */
    @Override
    protected void onResume() {
        super.onResume();
        String name = "Built-in driver";
        for (Drivers.Driver one : Drivers.installed(this)) {
            if (one.id.equals(prefs.driver())) {
                name = one.name;
            }
        }
        driver.setText(name);
        driverText.setText(prefs.driver().equals(Drivers.SYSTEM) && Drivers.recommended() != null
                ? "Another driver works better with this game on this device. Press to get it."
                : "The software that runs the graphics chip. Press to choose another, such as a Turnip driver.");
    }

    private void addGroup(String name) {
        page.addView(Ui.label(this, name), Ui.wide(this, 20));
    }

    /** The ready made sets. Each changes some of the settings below it. */
    private void addQuality() {
        LinearLayout row = Ui.row(this);
        Quality[] all = Quality.values();
        Button[] buttons = new Button[all.length];
        TextView about = Ui.text(this, "", 13, Ui.QUIET);
        showQuality = () -> {
            Quality now = Quality.current(prefs);
            for (int i = 0; i < all.length; i++) {
                buttons[i].setText((all[i] == now ? "✓ " : "") + all[i].title);
                Ui.choose(buttons[i], all[i] == now);
            }
            Quality.Speed speed = prefs.speed();
            about.setText((now == null ? "Your own mix of the settings below." : now.about) + "\n" + (speed == null
                    ? "To see how fast this device runs it, open the menu while you're on a track and choose Speed test."
                    : String.format(Locale.ROOT, "Last speed test: %s averaged %.0f frames per second.", speed.tested.title, speed.average)));
        };
        for (int i = 0; i < all.length; i++) {
            Quality one = all[i];
            buttons[i] = Ui.secondary(this, "", () -> {
                one.choose(prefs);
                for (Map.Entry<String, Switch> entry : switches.entrySet()) {
                    entry.getValue().setChecked(prefs.isOn(entry.getKey()));
                }
                marks.forEach(Runnable::run);
                showQuality.run();
            });
            LinearLayout.LayoutParams part = new LinearLayout.LayoutParams(0, Ui.WRAP, 1);
            part.setMarginStart(i == 0 ? 0 : Ui.dp(this, 8));
            row.addView(buttons[i], part);
        }
        showQuality.run();
        page.addView(row, Ui.wide(this, 6));
        page.addView(about, Ui.wide(this, 6));
    }

    private void addSwitch(String key, String name, String hint) {
        Switch view = Ui.toggle(this, name, prefs.isOn(key));
        view.setOnCheckedChangeListener((button, on) -> {
            prefs.setOn(key, on);
            showQuality.run();
        });
        switches.put(key, view);
        page.addView(view, Ui.wide(this, 4));
        page.addView(Ui.text(this, hint, 13, Ui.QUIET));
    }

    private interface Choice {
        void choose(int value);
    }

    /** A row of numbers of which one is chosen. */
    private void addNumbers(String name, String hint, int[] numbers, java.util.function.IntSupplier current, Choice choice) {
        String[] names = new String[numbers.length];
        for (int i = 0; i < names.length; i++) {
            names[i] = String.valueOf(numbers[i]);
        }
        java.util.function.IntSupplier place = () -> {
            int at = numbers.length - 1;
            while (at >= 0 && numbers[at] != current.getAsInt()) {
                at--;
            }
            return at;
        };
        addChoices(name, hint, names, place, at -> choice.choose(numbers[at]));
    }

    /** A row of words of which one is chosen, by its place. */
    private void addChoices(String name, String hint, String[] names, java.util.function.IntSupplier current, Choice choice) {
        page.addView(Ui.text(this, name, 16, Ui.WHITE), Ui.wide(this, 8));
        LinearLayout row = Ui.row(this);
        marks.add(Ui.choices(this, row, names, current, choice::choose));
        page.addView(row, Ui.wide(this, 6));
        page.addView(Ui.text(this, hint, 13, Ui.QUIET), Ui.wide(this, 6));
    }

    private void addVolume() {
        TextView name = Ui.text(this, "", 16, Ui.WHITE);
        page.addView(name, Ui.wide(this, 8));
        SeekBar bar = new SeekBar(this);
        bar.setMax(20);
        bar.setKeyProgressIncrement(1);
        bar.setProgress(prefs.volume() / 5);
        bar.setProgressTintList(ColorStateList.valueOf(Ui.AMBER));
        bar.setThumbTintList(ColorStateList.valueOf(Ui.AMBER));
        bar.setContentDescription("Game volume");
        name.setText("Game volume: " + prefs.volume() + "%");
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int step, boolean fromUser) {
                prefs.setVolume(step * 5);
                name.setText("Game volume: " + step * 5 + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        page.addView(bar, Ui.wide(this, 6));
    }
}

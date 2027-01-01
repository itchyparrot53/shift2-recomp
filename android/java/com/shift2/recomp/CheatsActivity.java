package com.shift2.recomp;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.ZoneId;
import java.util.Locale;

/** The cheats as switches. Nothing happens to the save on this screen but Undo: the rest goes in when the game starts (Cheats). */
public final class CheatsActivity extends Activity {
    private Cheats cheats;
    private LinearLayout page;
    private String notice = "";
    private boolean isProblem;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        page = Ui.column(this);
        int side = Ui.dp(this, 32);
        page.setPadding(side, Ui.dp(this, 20), side, Ui.dp(this, 20));
        ScrollView scroll = new ScrollView(this);
        scroll.setFocusable(false);
        scroll.addView(page);
        Ui.showPage(this, scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        cheats = new Cheats(this);
        show();
    }

    private void show() {
        page.removeAllViews();
        page.addView(Ui.heading(this, "Cheats"));
        page.addView(Ui.text(this, "Switch on what you like. Cheats take effect the next time you start the game, as long as it has a save. Your "
                + "progress is kept, and neither the disc nor the game is changed.", 14, Ui.TEXT), Ui.wide(this, 4));
        addCard(Ui.text(this, tellSave(), 15, Ui.WHITE));
        if (!notice.isEmpty()) {
            TextView view = Ui.text(this, notice, 15, isProblem ? Ui.WARNING : Ui.AMBER);
            view.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            addCard(view);
        }
        Switch first = add(Cheats.EVENTS, "All career events", "Opens every event in the career, up to GT1. Switch it off and they lock again. "
                + "Some events still need a car from the right class.");
        add(Cheats.MONEY, "Unlimited money", "Tops your cash up to $99,999,999 every time the game starts. Switch it off and you keep whatever is "
                + "left.");
        add(Cheats.GARAGE, "Bigger garage", "Room for " + SaveCheats.SLOTS + " cars. Stays in your save.");
        add(Cheats.CARS, "Every car", "All " + SaveCheats.carCount() + " cars on the disc in My Cars, with the bigger garage to hold them. Cars "
                + "from paid packs aren't included. Stays in your save.");
        add(Cheats.LEVEL, "Top driver level", "Takes you straight to driver level 20. Stays in your save. To open the events that levels unlock, "
                + "switch on All career events.");
        if (cheats.undoFile().exists()) {
            page.addView(Ui.secondary(this, "Undo the cheats", this::askUndo), Ui.wide(this, 16));
        }
        Button back = Ui.secondary(this, "Back", this::finish);
        page.addView(back, Ui.wide(this, cheats.undoFile().exists() ? 8 : 16));
        first.requestFocus();
    }

    private void addCard(TextView view) {
        view.setBackground(Ui.card(this));
        int inside = Ui.dp(this, 12);
        view.setPadding(inside, inside, inside, inside);
        page.addView(view, Ui.wide(this, 10));
    }

    private String tellSave() {
        File save = cheats.save();
        if (save == null) {
            return "There's no save yet. Start a career first, and your cheats will be added the next time you start the game after it has saved.";
        }
        try {
            SaveCheats.Facts facts = SaveCheats.facts(Files.readAllBytes(save.toPath()));
            return String.format(Locale.ROOT, "%s: $%,d, %d %s, %,d XP.\nWant to keep your career as it is? Make a copy under Saves first. Cheats only change the save you're playing.", name(), facts.money, facts.cars, facts.cars == 1 ? "car" : "cars", facts.points);
        } catch (SaveCheats.Problem e) {
            return e.getMessage();
        } catch (IOException | RuntimeException e) {
            Log.w("shift2", "cheats: save not read", e);
            return "The save couldn't be read.";
        }
    }

    /** The name of the save being played, once there are several. */
    private String name() {
        try {
            SaveList list = Prefs.saveList(this);
            return list.list().size() > 1 ? list.playing().name : "Your save";
        } catch (IOException e) {
            return "Your save";
        }
    }

    private Switch add(String key, String name, String about) {
        Switch view = Ui.toggle(this, name, cheats.isOn(key));
        view.setOnCheckedChangeListener((button, on) -> cheats.setOn(key, on));
        page.addView(view, Ui.wide(this, 10));
        page.addView(Ui.text(this, about, 13, Ui.QUIET));
        return view;
    }

    private void askUndo() {
        String day = Played.day(cheats.undoFile().lastModified(), System.currentTimeMillis(), ZoneId.systemDefault());
        Ui.ask(this, "Undo the cheats?", "Your save goes back to how it was before the first cheat, " + day + ". Anything you've played since then "
                + "will be lost.",
                new Ui.Answer("Undo", this::undo), new Ui.Answer("Cancel", null));
    }

    private void undo() {
        isProblem = true;
        if (Prefs.isGameRunning(this)) {
            notice = "The game is still running. Exit it first.";
        } else {
            try {
                cheats.undo();
                for (String key : new String[] {Cheats.MONEY, Cheats.GARAGE, Cheats.CARS, Cheats.LEVEL}) {
                    cheats.setOn(key, false);
                }
                notice = "Done. Your save is back to how it was before the cheats.";
                isProblem = false;
            } catch (SaveCheats.Problem e) {
                notice = e.getMessage();
            } catch (IOException | RuntimeException e) {
                Log.w("shift2", "cheats: undo", e);
                notice = "That didn't work. Your save hasn't been changed.";
            }
        }
        show();
    }
}

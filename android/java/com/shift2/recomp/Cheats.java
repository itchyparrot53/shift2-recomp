package com.shift2.recomp;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/**
 * The cheats as switches, of the save being played. EVENTS counts for one run of the game and changes nothing in the save (port/src/cheats.cpp). The others are
 * put into the save just before the game starts, while nothing else has it open. Money is filled up at every start. The garage, the cars
 * and the level stay in the save, so their switches go off once they are in.
 */
final class Cheats {
    static final String MONEY = "cheat money";
    static final String GARAGE = "cheat garage";
    static final String CARS = "cheat cars";
    static final String LEVEL = "cheat level";
    static final String EVENTS = "cheat events";

    private static final String[] ALL = {MONEY, GARAGE, CARS, LEVEL, EVENTS};

    private final Context context;
    private final Prefs prefs;
    /** The save that is being played. */
    private final String id;

    Cheats(Context context) {
        this(context, playing(context));
    }

    private Cheats(Context context, String id) {
        this.context = context;
        this.id = id;
        prefs = new Prefs(context);
    }

    /** While the saves are not in order, the switches of none. */
    private static String playing(Context context) {
        try {
            return Prefs.saveList(context).playing().id;
        } catch (IOException e) {
            Log.w("shift2", "the list of saves is not in order", e);
            return "none";
        }
    }

    /** Each save has switches of its own. The first has the names from before there were several. */
    String key(String cheat) {
        return id.equals(SaveList.FIRST) ? cheat : cheat + " " + id;
    }

    boolean isOn(String cheat) {
        return prefs.isOn(key(cheat));
    }

    void setOn(String cheat, boolean on) {
        prefs.setOn(key(cheat), on);
    }

    File save() {
        return SaveCheats.find(Prefs.userFolder(context));
    }

    /** The save as it was before the first cheat that stays. */
    File undoFile() {
        return new File(context.getFilesDir(), id.equals(SaveList.FIRST) ? "save-before-cheats" : "save-before-cheats-" + id);
    }

    /** A copy of a save has the switches of the first one. Its way back stays with that one. */
    static void copy(Context context, String from, String to) {
        forget(context, to);
        for (String cheat : ALL) {
            new Cheats(context, to).setOn(cheat, new Cheats(context, from).isOn(cheat));
        }
    }

    /** For a save that is new or gone: nothing is switched on. */
    static void forget(Context context, String save) {
        Cheats cheats = new Cheats(context, save);
        for (String cheat : ALL) {
            cheats.setOn(cheat, false);
        }
        cheats.undoFile().delete();
    }

    /** For the engine: the cheats that count while the game runs. */
    String live() {
        return isOn(EVENTS) ? "EVENTS" : "";
    }

    /** What stands in the way of a switched on cheat, for the player, or null. Not on the screen's own thread. */
    String prepare() {
        boolean stays = isOn(GARAGE) || isOn(CARS) || isOn(LEVEL);
        if (!stays && !isOn(MONEY)) {
            return null;
        }
        File save = save();
        if (save == null) {
            return "There's no save yet. Your cheats will be added the next time you start the game after it has saved.";
        }
        try {
            byte[] before = Files.readAllBytes(save.toPath());
            byte[] after = SaveCheats.apply(before, isOn(MONEY), isOn(GARAGE), isOn(CARS), isOn(LEVEL));
            if (after != before) {
                if (!undoFile().exists()) {
                    SaveCheats.write(undoFile(), before);
                }
                SaveCheats.write(save, after);
            }
            setOn(GARAGE, false);
            setOn(CARS, false);
            setOn(LEVEL, false);
            return null;
        } catch (SaveCheats.Problem e) {
            return e.getMessage() + " Your save hasn't been changed.";
        } catch (IOException | RuntimeException e) {
            Log.w("shift2", "cheats", e);
            return "The cheats couldn't be added. Check that you have enough free storage. Your save hasn't been changed.";
        }
    }

    void undo() throws IOException {
        File save = save();
        if (save == null) {
            throw new SaveCheats.Problem("There's no save on this device now, so nothing was changed.");
        }
        byte[] old = Files.readAllBytes(undoFile().toPath());
        SaveCheats.facts(old);
        SaveCheats.write(save, old);
        Files.delete(undoFile().toPath());
    }
}

package com.shift2.recomp;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/**
 * The cheats as switches. EVENTS counts for one run of the game and changes nothing in the save (port/src/cheats.cpp). The others are
 * put into the save just before the game starts, while nothing else has it open. Money is filled up at every start. The garage, the cars
 * and the level stay in the save, so their switches go off once they are in.
 */
final class Cheats {
    static final String MONEY = "cheat money";
    static final String GARAGE = "cheat garage";
    static final String CARS = "cheat cars";
    static final String LEVEL = "cheat level";
    static final String EVENTS = "cheat events";

    private Cheats() {
    }

    static File save(Context context) {
        return SaveCheats.find(Prefs.userFolder(context));
    }

    /** The save as it was before the first cheat that stays. */
    static File undoFile(Context context) {
        return new File(context.getFilesDir(), "save-before-cheats");
    }

    /** For the engine: the cheats that count while the game runs. */
    static String live(Prefs prefs) {
        return prefs.isOn(EVENTS) ? "EVENTS" : "";
    }

    /** What stands in the way of a switched on cheat, for the player, or null. Not on the screen's own thread. */
    static String prepare(Context context, Prefs prefs) {
        boolean stays = prefs.isOn(GARAGE) || prefs.isOn(CARS) || prefs.isOn(LEVEL);
        if (!stays && !prefs.isOn(MONEY)) {
            return null;
        }
        File save = save(context);
        if (save == null) {
            return "There's no save yet. Your cheats will be added the next time you start the game after it has saved.";
        }
        try {
            byte[] before = Files.readAllBytes(save.toPath());
            byte[] after = SaveCheats.apply(before, prefs.isOn(MONEY), prefs.isOn(GARAGE), prefs.isOn(CARS), prefs.isOn(LEVEL));
            if (after != before) {
                if (!undoFile(context).exists()) {
                    SaveCheats.write(undoFile(context), before);
                }
                SaveCheats.write(save, after);
            }
            prefs.setOn(GARAGE, false);
            prefs.setOn(CARS, false);
            prefs.setOn(LEVEL, false);
            return null;
        } catch (SaveCheats.Problem e) {
            return e.getMessage() + " Your save hasn't been changed.";
        } catch (IOException | RuntimeException e) {
            Log.w("shift2", "cheats", e);
            return "The cheats couldn't be added. Check that you have enough free storage. Your save hasn't been changed.";
        }
    }

    static void undo(Context context) throws IOException {
        File save = save(context);
        if (save == null) {
            throw new SaveCheats.Problem("There's no save on this device now, so nothing was changed.");
        }
        byte[] old = Files.readAllBytes(undoFile(context).toPath());
        SaveCheats.facts(old);
        SaveCheats.write(save, old);
        Files.delete(undoFile(context).toPath());
    }
}

package com.shift2.recomp;

import java.util.Locale;
import java.util.function.IntConsumer;

/**
 * The ready made sets of picture settings, from the fastest to the best looking. The most frames, colours, sound and controls
 * are the player's own and stay as they are.
 *
 * NOT MEASURED YET: what each costs has to be tried on the device (PROGRESS.md, "Quality presets"). To tune them, change the
 * lines below; both menus follow.
 */
enum Quality {
    LOW("Low", 1, 2, false, "The fastest and coolest. The console's own detail, with softer shadows and no blur at speed."),
    MEDIUM("Medium", 1, 1, true, "The console's own detail, with smoother edges."),
    HIGH("High", 2, 1, true, "Twice the console's detail, so distant cars and signs are clearer. Runs slower and warmer."),
    BEST("Best", 4, 0, true, "Four times the console's detail. The best looking, for the fastest devices only.");

    final String title;
    final String about;
    private final int detail;
    /** Which of Prefs.SAVINGS. */
    private final int saving;
    private final boolean isSmooth;

    Quality(String title, int detail, int saving, boolean isSmooth, String about) {
        this.title = title;
        this.detail = detail;
        this.saving = saving;
        this.isSmooth = isSmooth;
        this.about = about;
    }

    /** The one that the settings match, or null after the player changed one by hand. */
    static Quality current(Prefs prefs) {
        for (Quality one : values()) {
            if (prefs.detail() == one.detail && prefs.saving() == one.saving && prefs.isOn(Prefs.SMOOTH_EDGES) == one.isSmooth
                    && prefs.isOn(Prefs.UPSCALE) && prefs.isOn(Prefs.FAST) && !prefs.isOn(Prefs.SHARP)) {
                return one;
            }
        }
        return null;
    }

    static String name(Prefs prefs) {
        Quality now = current(prefs);
        return now == null ? "Custom" : now.title;
    }

    void choose(Prefs prefs) {
        prefs.setDetail(detail);
        prefs.setSaving(saving);
        prefs.setOn(Prefs.SMOOTH_EDGES, isSmooth);
        prefs.setOn(Prefs.UPSCALE, true);
        prefs.setOn(Prefs.FAST, true);
        prefs.setOn(Prefs.SHARP, false);
    }

    /** The line of the game's menu. The player's own mix is among the values only while it is what counts. */
    static GameMenu.Row row(Prefs prefs, String later, Runnable then) {
        Quality[] all = values();
        Quality now = current(prefs);
        String[] names = new String[all.length + (now == null ? 1 : 0)];
        for (int i = 0; i < all.length; i++) {
            names[i] = all[i].title;
        }
        if (now == null) {
            names[all.length] = name(prefs);
        }
        IntConsumer choose = at -> {
            if (at < all.length) {
                all[at].choose(prefs);
                then.run();
            }
        };
        return GameMenu.Row.values("Quality", (now == null ? "Your own mix of settings. Press to choose a preset." : now.about) + later, names,
                () -> current(prefs) == null ? all.length : current(prefs).ordinal(), choose);
    }

    /** What one speed test measured with a preset. Other presets are not estimated until their costs are measured. */
    static final class Speed {
        final Quality tested;
        final float average;
        final float slowest;

        Speed(Quality tested, float average, float slowest) {
            this.tested = tested;
            this.average = average;
            this.slowest = slowest;
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "%s %.1f %.1f", tested.name(), average, slowest);
        }

        static Speed parse(String text) {
            String[] parts = text.split(" ");
            try {
                return new Speed(valueOf(parts[0]), Float.parseFloat(parts[1]), Float.parseFloat(parts[2]));
            } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
                return null;
            }
        }
    }
}

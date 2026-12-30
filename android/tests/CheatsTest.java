package com.shift2.recomp;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;

/** Tests SaveCheats on copies of a real save: CheatsTest FOLDER-user EXPECTED OUT. EXPECTED comes from scripts/savecheat.py. */
public final class CheatsTest {
    private static int failed;

    private static void check(String what, boolean good) {
        System.out.println((good ? "pass  " : "FAIL  ") + what);
        failed += good ? 0 : 1;
    }

    private static boolean refuses(byte[] save) {
        try {
            SaveCheats.apply(save, true, true, true, true);
            return false;
        } catch (SaveCheats.Problem e) {
            return true;
        }
    }

    public static void main(String[] args) throws Exception {
        File save = SaveCheats.find(new File(args[0]));
        check("finds the save", save != null);
        byte[] before = Files.readAllBytes(save.toPath());
        SaveCheats.Facts was = SaveCheats.facts(before);
        System.out.println("      $" + was.money + ", " + was.cars + " cars, " + was.slots + " slots, " + was.points + " XP");
        check("nothing chosen, nothing changed", SaveCheats.apply(before, false, false, false, false) == before);
        byte[] all = SaveCheats.apply(before, true, true, true, true);
        SaveCheats.Facts now = SaveCheats.facts(all);
        check("money, slots, cars and XP are in", now.money == SaveCheats.MONEY && now.slots == SaveCheats.SLOTS && now.hasEveryCar()
                && now.points == SaveCheats.POINTS);
        check("same bytes as the save that was tried in the game", Arrays.equals(all, Files.readAllBytes(new File(args[1]).toPath())));
        check("a second time changes nothing", SaveCheats.apply(all, true, true, true, true) == all);
        byte[] money = SaveCheats.apply(before, true, false, false, false);
        SaveCheats.Facts only = SaveCheats.facts(money);
        check("money alone leaves the rest", only.money == SaveCheats.MONEY && only.cars == was.cars && only.slots == was.slots && only.points == was.points);
        check("refuses a save cut short", refuses(Arrays.copyOf(before, before.length - 100)));
        byte[] bad = before.clone();
        bad[0x12D4] ^= 1;
        check("refuses a wrong length", refuses(bad));
        check("refuses an empty file", refuses(new byte[0]));
        check("refuses another file", refuses(new byte[5000]));
        File out = new File(args[2]);
        Files.write(out.toPath(), before);
        SaveCheats.write(out, all);
        check("writes and leaves nothing beside it", Arrays.equals(Files.readAllBytes(out.toPath()), all) && !new File(out + ".new").exists());
        check("the save it read is as it was", Arrays.equals(Files.readAllBytes(save.toPath()), before));
        System.out.println(failed == 0 ? "ALL PASS" : failed + " FAILED");
        System.exit(failed == 0 ? 0 : 1);
    }
}

package com.shift2.recomp;

import java.io.File;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

/** UpdateTest PACKAGE KNOWN-FOLDER SCRATCH: unpacks the real update and compares it with files unpacked by other means. */
final class UpdateTest {
    public static void main(String[] args) throws Exception {
        int failed = 0;
        Path to = Paths.get(args[2]);
        try (FileChannel file = FileChannel.open(Paths.get(args[0]), StandardOpenOption.READ)) {
            Update update = Update.check(file);
            update.unpack(to.toFile());
            for (String name : update.files().keySet()) {
                boolean same = Arrays.equals(Files.readAllBytes(to.resolve(name)), Files.readAllBytes(Paths.get(args[1]).resolve(name)));
                System.out.println((same ? "ok   " : "WRONG ") + name + " " + new File(to.toFile(), name).length());
                failed += same ? 0 : 1;
            }
            failed += update.files().containsKey(Update.PROGRAM) ? 0 : 1;
        }
        byte[] all = Files.readAllBytes(Paths.get(args[0]));
        all[all.length / 2] ^= 1;
        failed += expect(to.resolve("changed"), all, Disc.Problem.OTHER_VERSION);
        failed += expect(to.resolve("other"), new byte[0xB000], Disc.Problem.OTHER_GAME);
        System.out.println(failed == 0 ? "PASS" : failed + " FAILED");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static int expect(Path path, byte[] content, Disc.Problem problem) throws Exception {
        Files.write(path, content);
        try (FileChannel file = FileChannel.open(path, StandardOpenOption.READ)) {
            Update.check(file);
        } catch (Disc.DiscException e) {
            System.out.println((e.problem == problem ? "ok   " : "WRONG ") + path.getFileName() + " " + e.problem);
            return e.problem == problem ? 0 : 1;
        }
        return 1;
    }
}

package com.shift2.recomp;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Changes a player's own save for the cheats. Files only and nothing of Android, so that scripts/test-cheats.ps1 can test it on the
 * PC (android/tests/CheatsTest.java). scripts/savecheat.py does the same, and its saves were tried in the game.
 *
 * A save is a row of parts after some settings of the controllers. Each part is a number that names it, the length of its XML plus 4,
 * the length, the XML, and zeros up to a multiple of 4. There is no checksum. Anything that is not exactly like that is refused.
 */
final class SaveCheats {
    /** Its message is for the player. */
    static final class Problem extends IOException {
        Problem(String message) {
            super(message);
        }
    }

    static final long MONEY = 99_999_999;
    static final int SLOTS = 200;
    /** Far beyond what level 20, the last one, takes. */
    static final long POINTS = 3_000_000;

    private static final int MAGIC = 0x3406FC98;
    private static final int CARS_PART = 0x9E5F4000;
    private static final int POINTS_PART = 0x90702A7F;
    private static final int FIRST_ID = 0xBF600000;
    private static final byte[] XML = "<?xml".getBytes(StandardCharsets.ISO_8859_1);
    private static final Pattern SAVE = Pattern.compile("(?i)nfs-shift-2-profile\\w+");
    private static final Pattern MONEY_NOW = Pattern.compile("(<prop name=\"Career Prize Money\" data=\")([^\"]*)");
    private static final Pattern SLOTS_NOW = Pattern.compile("(<prop name=\"PULCCarSlotCount\" data=\")([^\"]*)");
    private static final Pattern CAR_NAME = Pattern.compile("<prop name=\"A\" data=\"([^\"]*)\"");
    private static final Pattern CAR = Pattern.compile("<data class=\"VehicleUpgradeProfile\" id.*?</data>");
    private static final Pattern CAR_COUNT = Pattern.compile("(<prop name=\"VehicleUpgrades\" elements=\")\\d+");
    private static final Pattern POINTS_NOW = Pattern.compile("<prop name=\"Points\"><funcpropdata>(.*?)</funcpropdata>");
    private static final Pattern VALUE = Pattern.compile("v=\"(\\d+)\"");

    /** The cars of the disc and the update that the game lets a player own, with their prices. Those of paid packs are not here. */
    private static final Map<String, Integer> CARS = new LinkedHashMap<>();

    static {
        String all = "ac_cobra_427:115000 acura_nsx:64000 alfa_romeo_8c:154000 alfa_romeo_giulietta:17900 alpina_b6_gt3:372000 "
            + "aston_martin_db9:122800 aston_martin_dbr9:795000 aston_martin_dbrs9:307000 aston_martin_v8_vantage_n400:120000 "
            + "audi_r8:125000 audi_r8_lms:378000 audi_rs4:79000 audi_s3:19000 audi_s4:26000 audi_tt:22100 "
            + "bentley_continental:172500 bmw_135:28000 bmw_m1:500000 bmw_m3_e30:24700 bmw_m3_e36:19900 bmw_m3_e46:33000 "
            + "bmw_m3_e92:85000 bmw_m6:110000 bmw_z4_2010:55800 bmw_z4_m:45200 bugatti_veyron:1700000 camaro:58000 "
            + "caterham_r500:61500 ccx:600000 chevrolet_cobalt:18500 chevrolet_corvette_1967:95000 "
            + "chevrolet_corvette_c6r_gt1:615000 chevrolet_corvette_gt3:315000 dodge_challenger_rt_1971:41000 "
            + "dodge_challenger_srt8:45600 dodge_charger_rt_69:39000 dodge_vipersrt10:88500 ford_escort_rs:17500 "
            + "ford_focus_rs:31500 ford_focusst:16300 ford_gt:185000 ford_gt_gt1:620000 ford_gt_gt3:362000 "
            + "ford_mustang_2010:61200 gumpert_apollo:580000 honda_civic_si:16000 honda_s2000:19600 infiniti_g35:22000 "
            + "jaguar_xkr:97500 lamborghini_gallardo_gt3:375000 lamborghini_gallardo_lp560-4:175800 "
            + "lamborghini_murcielago_lp640:248200 lamborghini_murcielago_r-sv_gt1:620000 lamborghini_reventon:1250000 "
            + "lancia_delta:20000 lexus_is-f:45000 lexus_lfa:250000 lotus_elise:35000 maserati_gt_s:120000 "
            + "maserati_mc12:815000 mazda_mx5:19250 mazda_rx7_fc:5200 mazda_rx8:20600 mclaren_f1:2000000 "
            + "mercedes_190e_evo2:33200 mercedes_sl65:142000 mercedes_slr722:395000 mercedes_slr_moss:1100000 "
            + "mercedes_sls:183000 mitsubishi_evoix:24500 mitsubishi_evox:28500 nissan_240sx:5000 nissan_350z:21000 "
            + "nissan_370z:33200 nissan_gtr:132000 nissan_gtr_specv:170000 nissan_s14a:10500 nissan_s15:22000 "
            + "nissan_skyline_r32:25200 nissan_skyline_r34:65000 pagani_c9:1265000 pagani_zonda:720000 pagani_zonda_r:1200000 "
            + "porsche_918:550000 porsche_997_cupr:351000 porsche_997gt2:195200 porsche_997gt3rs:125000 "
            + "porsche_997gt3rsr:494000 porsche_carrera_gt:362000 porsche_cayman_s:84200 radical_sr3:120000 "
            + "renault_megane:18500 rx7:24800 scion_tc:11500 seat_leon_cupra:18000 shelby_gt500_67:143000 "
            + "subaru_impreza_sti:23100 toyota_corolla:5500 toyota_supra:29100 vw_golf_gti:18000 vw_golf_mk1:4500 "
            + "vw_scirocco:18800";
        for (String car : all.split(" ")) {
            int colon = car.indexOf(':');
            CARS.put(car.substring(0, colon), Integer.valueOf(car.substring(colon + 1)));
        }
    }

    private static final class Part {
        final int name;
        String xml;

        Part(int name, String xml) {
            this.name = name;
            this.xml = xml;
        }
    }

    private final byte[] head;
    private final List<Part> parts = new ArrayList<>();

    private SaveCheats(byte[] save) throws Problem {
        int first = indexOf(save, XML) - 12;
        if (save.length < 16 || ByteBuffer.wrap(save).getInt() != MAGIC || first < 4) {
            throw new Problem("This version of the app doesn't recognise this save.");
        }
        head = java.util.Arrays.copyOf(save, first);
        ByteBuffer from = ByteBuffer.wrap(save);
        int at = first;
        while (at < save.length) {
            if (at + 12 > save.length) {
                throw new Problem("This save is incomplete.");
            }
            int length = from.getInt(at + 8);
            if (length < XML.length || length > save.length - at - 12 || from.getInt(at + 4) != length + 4) {
                throw new Problem("This save is damaged, or this version of the app doesn't recognise it.");
            }
            parts.add(new Part(from.getInt(at), new String(save, at + 12, length, StandardCharsets.ISO_8859_1)));
            at += 12 + length;
            at += at < save.length ? -length & 3 : 0;
        }
        // What is written back unchanged has to be what was read.
        byte[] same = bytes();
        if (save.length > same.length || !java.util.Arrays.equals(save, java.util.Arrays.copyOf(same, save.length))) {
            throw new Problem("This save has something in it that this version of the app doesn't recognise.");
        }
    }

    private byte[] bytes() {
        int size = head.length;
        for (Part part : parts) {
            size += 12 + part.xml.length() + (-part.xml.length() & 3);
        }
        ByteBuffer to = ByteBuffer.allocate(size);
        to.put(head);
        for (Part part : parts) {
            int length = part.xml.length();
            to.putInt(part.name).putInt(length + 4).putInt(length).put(part.xml.getBytes(StandardCharsets.ISO_8859_1));
            to.position(to.position() + (-length & 3));
        }
        return to.array();
    }

    private static int indexOf(byte[] in, byte[] what) {
        for (int at = 0; at + what.length <= in.length; at++) {
            int k = 0;
            while (k < what.length && in[at + k] == what[k]) {
                k++;
            }
            if (k == what.length) {
                return at;
            }
        }
        return -1;
    }

    private Part part(int name) throws Problem {
        for (Part part : parts) {
            if (part.name == name) {
                return part;
            }
        }
        throw new Problem("This save isn't ready for that yet. Play one event first.");
    }

    private Part partWith(Pattern pattern) throws Problem {
        for (Part part : parts) {
            if (pattern.matcher(part.xml).find()) {
                return part;
            }
        }
        throw new Problem("This save isn't ready for that yet. Play one event first.");
    }

    private long number(Pattern pattern) throws Problem {
        Matcher found = pattern.matcher(partWith(pattern).xml);
        try {
            return found.find() ? Long.parseLong(found.group(2)) : 0;
        } catch (NumberFormatException e) {
            throw new Problem("This save has something in it that this version of the app doesn't recognise.");
        }
    }

    private void set(Pattern pattern, long value) throws Problem {
        Part part = partWith(pattern);
        part.xml = pattern.matcher(part.xml).replaceFirst("$1" + value);
    }

    /** What a save holds, for the screen. */
    static final class Facts {
        long money;
        int cars;
        long slots;
        long points;

        boolean hasEveryCar() {
            return cars >= CARS.size();
        }
    }

    static int carCount() {
        return CARS.size();
    }

    private Set<String> owned() throws Problem {
        Set<String> names = new HashSet<>();
        Matcher found = CAR_NAME.matcher(part(CARS_PART).xml);
        while (found.find()) {
            names.add(found.group(1).toLowerCase(java.util.Locale.ROOT));
        }
        return names;
    }

    static Facts facts(byte[] save) throws Problem {
        SaveCheats now = new SaveCheats(save);
        Facts facts = new Facts();
        facts.money = now.number(MONEY_NOW);
        facts.slots = now.number(SLOTS_NOW);
        facts.cars = now.owned().size();
        Matcher points = POINTS_NOW.matcher(now.part(POINTS_PART).xml);
        if (points.find()) {
            Matcher value = VALUE.matcher(points.group(1));
            while (value.find()) {
                facts.points += Long.parseLong(value.group(1));
            }
        }
        return facts;
    }

    /** The save with the chosen cheats in it, or the very same array when it has them all. */
    static byte[] apply(byte[] save, boolean money, boolean garage, boolean cars, boolean level) throws Problem {
        Facts facts = facts(save);
        SaveCheats now = new SaveCheats(save);
        boolean isChanged = false;
        if (money && facts.money < MONEY) {
            now.set(MONEY_NOW, MONEY);
            isChanged = true;
        }
        if ((garage || cars) && facts.slots < SLOTS) {
            now.set(SLOTS_NOW, SLOTS);
            isChanged = true;
        }
        if (cars) {
            isChanged |= now.addCars();
        }
        if (level && facts.points < POINTS) {
            Part part = now.part(POINTS_PART);
            Matcher points = POINTS_NOW.matcher(part.xml);
            if (points.find()) {
                long third = POINTS / 3;
                part.xml = part.xml.substring(0, points.start(1)) + "<data v=\"" + third + "\" /><data v=\"" + third + "\" /><data v=\""
                        + (POINTS - 2 * third) + "\" />" + part.xml.substring(points.end(1));
                isChanged = true;
            }
        }
        return isChanged ? now.bytes() : save;
    }

    /**
     * Adds each missing car as a copy of one the player has, without its parts. The save's names for a car's values are one letter:
     * A its file, B to Y what is built in, 1 whether the game must work out its class again, 7 the kilometres driven, 8 what it cost.
     * The game crashes when some of the others are missing or 0, so those stay as they are.
     */
    private boolean addCars() throws Problem {
        Part part = part(CARS_PART);
        Set<String> owned = owned();
        Matcher found = CAR.matcher(part.xml);
        if (!found.find()) {
            throw new Problem("Choose your first car in the career, then the rest can be added.");
        }
        String like = found.group();
        int end = found.end();
        while (found.find()) {
            end = found.end();
        }
        for (char slot = 'B'; slot <= 'Y'; slot++) {
            like = with(like, slot, "0");
        }
        like = with(with(like, '1', "true"), '7', "0");
        StringBuilder more = new StringBuilder();
        int id = FIRST_ID;
        int count = owned.size();
        for (Map.Entry<String, Integer> car : CARS.entrySet()) {
            if (owned.contains(car.getKey())) {
                continue;
            }
            while (part.xml.contains(String.format("0x%08X", id))) {
                id += 0x100;
            }
            String entry = like.replaceFirst("id=\"0x[0-9A-Fa-f]+\"", String.format("id=\"0x%08X\"", id));
            more.append(with(with(entry, 'A', car.getKey()), '8', String.valueOf(car.getValue())));
            id += 0x100;
            count++;
        }
        if (more.length() == 0) {
            return false;
        }
        part.xml = CAR_COUNT.matcher(part.xml.substring(0, end) + more + part.xml.substring(end)).replaceFirst("$1" + count);
        return true;
    }

    private static String with(String car, char name, String value) {
        return car.replaceFirst("(<prop name=\"" + name + "\" data=\")[^\"]*", "$1" + Matcher.quoteReplacement(value));
    }

    /** The newest save of a player's profile in the engine's folder "user", or null. */
    static File find(File user) {
        File newest = null;
        for (File profile : list(user)) {
            if (!profile.getName().matches("(?!0{16})[0-9A-F]{16}")) {
                continue;
            }
            for (File folder : list(new File(profile, "45410934/00000001"))) {
                for (File file : list(folder)) {
                    if (file.isFile() && SAVE.matcher(file.getName()).matches() && begins(file)
                            && (newest == null || file.lastModified() > newest.lastModified())) {
                        newest = file;
                    }
                }
            }
        }
        return newest;
    }

    private static File[] list(File folder) {
        File[] files = folder.listFiles();
        return files == null ? new File[0] : files;
    }

    private static boolean begins(File file) {
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            return in.readInt() == MAGIC;
        } catch (IOException e) {
            return false;
        }
    }

    /** Writes a file beside the old one, reads it back and only then puts it in the old one's place. */
    static void write(File file, byte[] bytes) throws IOException {
        File fresh = new File(file.getParentFile(), file.getName() + ".new");
        try {
            try (FileOutputStream out = new FileOutputStream(fresh)) {
                out.write(bytes);
                out.getFD().sync();
            }
            if (!java.util.Arrays.equals(Files.readAllBytes(fresh.toPath()), bytes)) {
                throw new IOException("not written as it should be");
            }
            Files.move(fresh.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(fresh.toPath());
        }
    }
}

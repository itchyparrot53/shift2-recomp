package com.shift2.recomp;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the player's title update, a console package with a few files in it. It never writes to it.
 *
 * No Android classes here, so that android/tests can run it on a PC.
 */
final class Update {
    /** SHA-256 of the package that the recompiler's settings are for: title update 2, version 0.0.2.4. */
    static final String SHA256 = "062db771fd9ec9a3bd2c9db4ad625ff6c29bbf4827797adb59817063503fd556";
    static final long SIZE = 3739648;
    /** The change of the game's program, one of the files in it. */
    static final String PROGRAM = "default.xexp";

    private static final int BLOCK = 0x1000;
    private static final int PER_TABLE = 0xAA;
    private static final int TITLE_UPDATE = 0xB0000;
    /** More than any update of this game has. */
    private static final long LARGEST = 64 << 20;

    private final byte[] data;
    private final int start;
    private final int tables;

    private Update(byte[] data) {
        this.data = data;
        ByteBuffer head = ByteBuffer.wrap(data);
        start = (head.getInt(0x340) + BLOCK - 1) & -BLOCK;
        // Packages that are only read have one table of checksums where the others have two.
        tables = (data[0x37B] & 1) != 0 ? 1 : 2;
    }

    /** Whether a file is an update of this game, of whatever version. Reads only its first bytes. */
    static boolean isForThisGame(FileChannel file) throws IOException {
        if (file.size() < 0xA000 || file.size() > LARGEST) {
            return false;
        }
        ByteBuffer head = ByteBuffer.wrap(read(file, 0x400));
        int kind = head.getInt(0);
        return (kind == 0x4C495645 || kind == 0x50495253) && head.getInt(0x344) == TITLE_UPDATE && head.getInt(0x360) == Disc.TITLE_ID;
    }

    /** Checks the whole package and returns it when it is the right one. */
    static Update check(FileChannel file) throws IOException {
        if (!isForThisGame(file)) {
            throw new Disc.DiscException(Disc.Problem.OTHER_GAME, "not an update of this game", 0);
        }
        byte[] data = read(file, (int) file.size());
        String hash = Disc.sha256(data);
        if (!hash.equals(SHA256)) {
            throw new Disc.DiscException(Disc.Problem.OTHER_VERSION, "update " + hash, 0);
        }
        return new Update(data);
    }

    /** Writes the files of the package below a folder. One that is there already is replaced. */
    void unpack(File folder) throws IOException {
        String inside = folder.getCanonicalPath() + File.separator;
        for (Map.Entry<String, byte[]> file : files().entrySet()) {
            File to = new File(folder, file.getKey());
            if (!to.getCanonicalPath().startsWith(inside)) {
                throw damaged();
            }
            to.getParentFile().mkdirs();
            File part = new File(to.getPath() + ".part");
            Files.write(part.toPath(), file.getValue());
            Files.move(part.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** The content of each file, by its path. */
    Map<String, byte[]> files() throws IOException {
        int count = (data[0x37C] & 0xFF) | (data[0x37D] & 0xFF) << 8;
        byte[] list = join(number(0x37E), count, false);
        List<String> paths = new ArrayList<>();
        Map<String, byte[]> files = new LinkedHashMap<>();
        for (int at = 0; at + 0x40 <= list.length && list[at] != 0; at += 0x40) {
            int flags = list[at + 0x28] & 0xFF;
            ByteBuffer entry = ByteBuffer.wrap(list, at, 0x40);
            int folder = entry.getShort(at + 0x32);
            if (folder >= paths.size()) {
                throw damaged();
            }
            String path = (folder < 0 ? "" : paths.get(folder) + "/")
                    + new String(list, at, Math.min(flags & 0x3F, 0x28), StandardCharsets.ISO_8859_1);
            paths.add(path);
            if ((flags & 0x80) != 0) {
                continue;
            }
            int length = entry.getInt(at + 0x34);
            int first = (list[at + 0x2F] & 0xFF) | (list[at + 0x30] & 0xFF) << 8 | (list[at + 0x31] & 0xFF) << 16;
            if (length < 0 || length > data.length) {
                throw damaged();
            }
            files.put(path, java.util.Arrays.copyOf(join(first, (length + BLOCK - 1) / BLOCK, (flags & 0x40) != 0), length));
        }
        return files;
    }

    private int number(int at) {
        return (data[at] & 0xFF) | (data[at + 1] & 0xFF) << 8 | (data[at + 2] & 0xFF) << 16;
    }

    /** Blocks one after the other, by the chain in the tables unless they lie in one piece. */
    private byte[] join(int block, int count, boolean inOnePiece) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int i = 0; i < count; i++) {
            long at = place(block);
            if (at < 0 || at + BLOCK > data.length) {
                throw damaged();
            }
            out.write(data, (int) at, BLOCK);
            block = inOnePiece ? block + 1 : next(block);
        }
        return out.toByteArray();
    }

    /** Where a block of content is: tables of checksums stand before every 170 blocks, and before every 170 of those. */
    private long place(int block) {
        long at = block;
        for (long group = PER_TABLE, level = 0; level < 3; level++, group *= PER_TABLE) {
            at += tables * ((block + group) / group);
            if (block < group) {
                break;
            }
        }
        return start + at * BLOCK;
    }

    /** The block that follows, as the table before this group of blocks says. */
    private int next(int block) throws IOException {
        long at = place(block - block % PER_TABLE) - (long) tables * BLOCK + (block % PER_TABLE) * 0x18L + 0x15;
        if (at < 0 || at + 3 > data.length) {
            throw damaged();
        }
        return (data[(int) at] & 0xFF) << 16 | (data[(int) at + 1] & 0xFF) << 8 | (data[(int) at + 2] & 0xFF);
    }

    private static IOException damaged() {
        return new Disc.DiscException(Disc.Problem.DAMAGED, "the package is damaged", 0);
    }

    private static byte[] read(FileChannel file, int length) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(length);
        while (buffer.hasRemaining()) {
            if (file.read(buffer, buffer.position()) < 0) {
                throw new EOFException();
            }
        }
        return buffer.array();
    }
}

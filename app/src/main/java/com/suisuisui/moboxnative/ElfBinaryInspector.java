package com.suisuisui.moboxnative;

import java.io.File;
import java.io.RandomAccessFile;

/** Minimal ELF header validation for runtime executables; does not execute or load binaries. */
public final class ElfBinaryInspector {
    public static final int EM_X86_64 = 62;
    public static final int EM_AARCH64 = 183;

    private ElfBinaryInspector() {}

    public static boolean isElf64(File file, int... allowedMachines) {
        if (file == null || !file.isFile() || !file.canRead()) return false;
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            if (in.length() < 64) return false;
            if (in.readUnsignedByte() != 0x7f || in.readUnsignedByte() != 'E'
                    || in.readUnsignedByte() != 'L' || in.readUnsignedByte() != 'F') return false;
            int elfClass = in.readUnsignedByte();
            int data = in.readUnsignedByte();
            if (elfClass != 2 || data != 1) return false; // ELF64, little-endian
            in.seek(18);
            int machine = in.readUnsignedByte() | (in.readUnsignedByte() << 8);
            for (int allowed : allowedMachines) if (machine == allowed) return true;
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static boolean isAarch64Executable(File file) {
        return isElf64(file, EM_AARCH64);
    }

    /** Wine may be native AArch64 or x86_64 and run through Box64. */
    public static boolean isWineExecutable(File file) {
        return isElf64(file, EM_AARCH64, EM_X86_64);
    }
}

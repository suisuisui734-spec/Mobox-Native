package com.suisuisui.moboxnative;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Builds a shell-free PRoot invocation for a Linux guest.
 * This only starts a Linux command; it does not imply Wine or Windows launch support.
 */
public final class PRootLauncher {
    private PRootLauncher() {}

    public static List<String> buildCommand(File proot, File guestRoot,
                                             String guestWorkingDirectory,
                                             List<String> guestCommand) throws IOException {
        if (proot == null || !proot.isFile() || !proot.canExecute())
            throw new IOException("PRoot executable is missing or not executable");
        if (guestRoot == null || !guestRoot.isDirectory())
            throw new IOException("Linux guest root filesystem is missing");
        if (guestWorkingDirectory == null || !guestWorkingDirectory.startsWith("/")
                || guestWorkingDirectory.indexOf('\0') >= 0)
            throw new IllegalArgumentException("Guest working directory must be an absolute path");
        if (guestCommand == null || guestCommand.isEmpty())
            throw new IllegalArgumentException("Guest command is empty");
        for (String arg : guestCommand) {
            if (arg == null || arg.isEmpty() || arg.indexOf('\0') >= 0)
                throw new IllegalArgumentException("Invalid guest command argument");
        }
        File canonicalProot=proot.getCanonicalFile();
        File canonicalRoot=guestRoot.getCanonicalFile();
        List<String> args=new ArrayList<>();
        args.add(canonicalProot.getAbsolutePath());
        args.add("-0");
        args.add("-r");
        args.add(canonicalRoot.getAbsolutePath());
        args.add("-w");
        args.add(guestWorkingDirectory);
        args.add("-b");
        args.add("/dev");
        args.add("-b");
        args.add("/proc");
        args.add("--");
        args.addAll(guestCommand);
        return Collections.unmodifiableList(args);
    }

    public static Process start(File proot, File guestRoot, String guestWorkingDirectory,
                                List<String> guestCommand) throws IOException {
        List<String> command=buildCommand(proot,guestRoot,guestWorkingDirectory,guestCommand);
        return new ProcessBuilder(command).redirectErrorStream(true).start();
    }
}

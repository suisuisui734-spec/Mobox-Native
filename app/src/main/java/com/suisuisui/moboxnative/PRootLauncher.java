package com.suisuisui.moboxnative;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Builds shell-free PRoot invocations for a Linux guest and explicit bind mounts. */
public final class PRootLauncher {
    private PRootLauncher() {}

    public static final class BindMount {
        public final File source;
        public final String destination;
        public BindMount(File source,String destination) {
            if(source==null) throw new IllegalArgumentException("Bind source is required");
            if(destination==null || !destination.startsWith("/") || destination.indexOf(':')>=0
                    || destination.indexOf('\0')>=0 || destination.contains("/../")
                    || destination.endsWith("/.."))
                throw new IllegalArgumentException("Invalid bind destination");
            this.source=source;
            this.destination=destination;
        }
    }

    public static List<String> buildCommand(File proot,File guestRoot,String guestWorkingDirectory,
                                             List<String> guestCommand) throws IOException {
        return buildCommand(proot,guestRoot,guestWorkingDirectory,Collections.emptyList(),guestCommand);
    }

    public static List<String> buildCommand(File proot,File guestRoot,String guestWorkingDirectory,
                                             List<BindMount> binds,List<String> guestCommand) throws IOException {
        if(proot==null || !proot.isFile() || !proot.canExecute())
            throw new IOException("PRoot executable is missing or not executable");
        if(guestRoot==null || !guestRoot.isDirectory())
            throw new IOException("Linux guest root filesystem is missing");
        if(guestWorkingDirectory==null || !guestWorkingDirectory.startsWith("/")
                || guestWorkingDirectory.indexOf('\0')>=0)
            throw new IllegalArgumentException("Guest working directory must be an absolute path");
        if(guestCommand==null || guestCommand.isEmpty())
            throw new IllegalArgumentException("Guest command is empty");
        if(binds==null) throw new IllegalArgumentException("Bind list is required");
        for(String arg:guestCommand)
            if(arg==null || arg.isEmpty() || arg.indexOf('\0')>=0)
                throw new IllegalArgumentException("Invalid guest command argument");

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
        for(BindMount bind:binds) {
            if(bind==null || !bind.source.exists())
                throw new IOException("Bind source is missing");
            args.add("-b");
            args.add(bind.source.getCanonicalPath()+":"+bind.destination);
        }
        // The pinned PRoot CLI stops parsing options at the first non-option argument.
        // It does not implement the GNU-style "--" option terminator.
        args.addAll(guestCommand);
        return Collections.unmodifiableList(args);
    }

    public static Process start(File proot,File guestRoot,String guestWorkingDirectory,
                                List<String> guestCommand) throws IOException {
        return TrackedProcessLauncher.start(new ProcessBuilder(
                buildCommand(proot,guestRoot,guestWorkingDirectory,guestCommand))
                .redirectErrorStream(true));
    }

    public static Process start(File proot,File guestRoot,String guestWorkingDirectory,
                                List<BindMount> binds,List<String> guestCommand) throws IOException {
        return TrackedProcessLauncher.start(new ProcessBuilder(buildCommand(proot,guestRoot,guestWorkingDirectory,binds,guestCommand)).redirectErrorStream(true));
    }
}

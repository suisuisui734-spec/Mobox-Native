package com.suisuisui.moboxnative;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class WineProcessSupervisorTest {
    @Test public void buildsBox64WineCommandForContainerExecutable() {
        List<String> command=WineProcessSupervisor.buildGuestCommand(
                "/container/games/selected-game.exe");
        assertEquals("/usr/local/bin/box64",command.get(0));
        assertEquals("/wine-rootfs/usr/lib/wine/wine64",command.get(1));
        assertEquals("/container/games/selected-game.exe",command.get(2));
    }

    @Test(expected=IllegalArgumentException.class)
    public void rejectsExecutableOutsideContainer() {
        WineProcessSupervisor.buildGuestCommand("/tmp/selected-game.exe");
    }

    @Test(expected=IllegalArgumentException.class)
    public void rejectsContainerPathTraversal() {
        WineProcessSupervisor.buildGuestCommand("/container/../outside.exe");
    }

    @Test public void gameRunsFromItsInstallDirectory() {
        assertEquals("/container/games/Example",
                WineProcessSupervisor.guestWorkingDirectoryFor("games/Example/game.exe"));
        assertEquals("/container",
                WineProcessSupervisor.guestWorkingDirectoryFor("setup.exe"));
    }

    @Test(expected=SecurityException.class)
    public void rejectsRelativeParentTraversalForWorkingDirectory() {
        WineProcessSupervisor.guestWorkingDirectoryFor("games/../outside/game.exe");
    }

    @Test(expected=IllegalArgumentException.class)
    public void rejectsAbsoluteWorkingDirectoryPath() {
        WineProcessSupervisor.guestWorkingDirectoryFor("/tmp/game.exe");
    }

    @Test(expected=IllegalArgumentException.class)
    public void rejectsNonExeWorkingDirectoryPath() {
        WineProcessSupervisor.guestWorkingDirectoryFor("games/game.dll");
    }
}

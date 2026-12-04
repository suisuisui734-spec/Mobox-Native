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
}

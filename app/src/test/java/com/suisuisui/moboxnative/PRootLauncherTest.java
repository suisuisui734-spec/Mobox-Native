package com.suisuisui.moboxnative;

import org.junit.Test;
import java.io.File;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class PRootLauncherTest {
    @Test public void buildsArgumentVectorWithoutShellInterpolation() throws Exception {
        File dir=java.nio.file.Files.createTempDirectory("proot-test").toFile();
        File binary=new File(dir,"proot");
        assertTrue(binary.createNewFile());
        assertTrue(binary.setExecutable(true));
        File root=new File(dir,"guest");
        assertTrue(root.mkdir());
        List<String> args=PRootLauncher.buildCommand(binary,root,"/home/user",
                Arrays.asList("/usr/bin/env","VALUE=a b","/bin/sh"));
        assertEquals(binary.getCanonicalPath(),args.get(0));
        assertTrue(args.contains("-0"));
        assertTrue(args.contains(root.getCanonicalPath()));
        assertTrue(args.contains("/home/user"));
        assertTrue(args.contains("VALUE=a b"));
        assertEquals("--",args.get(args.indexOf("/proc")+1));
    }

    @Test(expected=IllegalArgumentException.class)
    public void rejectsRelativeGuestWorkingDirectory() throws Exception {
        File dir=java.nio.file.Files.createTempDirectory("proot-test").toFile();
        File binary=new File(dir,"proot");
        assertTrue(binary.createNewFile());
        assertTrue(binary.setExecutable(true));
        File root=new File(dir,"guest");
        assertTrue(root.mkdir());
        PRootLauncher.buildCommand(binary,root,"relative",Arrays.asList("/bin/sh"));
    }

    @Test(expected=IllegalArgumentException.class)
    public void rejectsEmptyGuestCommand() throws Exception {
        File dir=java.nio.file.Files.createTempDirectory("proot-test").toFile();
        File binary=new File(dir,"proot");
        assertTrue(binary.createNewFile());
        assertTrue(binary.setExecutable(true));
        File root=new File(dir,"guest");
        assertTrue(root.mkdir());
        PRootLauncher.buildCommand(binary,root,"/",java.util.Collections.emptyList());
    }
}

package com.suisuisui.moboxnative;

import android.content.Context;
import android.content.ContextWrapper;
import org.junit.Test;
import java.io.File;
import java.nio.file.Files;
import static org.junit.Assert.*;

public class ContainerManagerTest {
    private Context context(File filesDir) {
        return new ContextWrapper(null) {
            @Override public File getFilesDir() { return filesDir; }
        };
    }

    @Test public void createsListsReopensAndDeletesContainerWorkspace() throws Exception {
        File filesDir=Files.createTempDirectory("mobox-container-test").toFile();
        Context context=context(filesDir);
        ContainerConfig created=ContainerManager.create(context,"Smoke Test");

        assertTrue(new File(filesDir,"containers/"+created.id+"/prefix").isDirectory());
        assertEquals(created.id,ContainerManager.open(context,created.id).id);
        assertEquals(1,ContainerManager.list(context).size());
        assertEquals(WinePrefixManager.STATE_PENDING,
                WinePrefixManager.getState(context,created));

        assertTrue(ContainerManager.delete(context,created.id));
        assertTrue(ContainerManager.list(context).isEmpty());
        try {
            ContainerManager.open(context,created.id);
            fail("Deleted container must not reopen");
        } catch (IllegalArgumentException expected) {
            assertEquals("Container does not exist",expected.getMessage());
        }
    }

    @Test public void rejectsContainerPathTraversal() throws Exception {
        File filesDir=Files.createTempDirectory("mobox-container-test").toFile();
        try {
            ContainerManager.open(context(filesDir),"../../outside");
            fail("Invalid IDs must be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals("Invalid container ID",expected.getMessage());
        }
    }
}

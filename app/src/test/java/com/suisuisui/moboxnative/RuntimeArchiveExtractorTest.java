package com.suisuisui.moboxnative;

import org.junit.Test;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import static org.junit.Assert.*;

public class RuntimeArchiveExtractorTest {
    private File zip(File dir, String name, String entry, String value) throws Exception {
        File f=new File(dir,name);
        try(ZipOutputStream out=new ZipOutputStream(new FileOutputStream(f))){
            out.putNextEntry(new ZipEntry(entry));
            out.write(value.getBytes("UTF-8"));
            out.closeEntry();
        }
        return f;
    }

    @Test public void extractsNormalZipIntoTarget() throws Exception {
        File temp=Files.createTempDirectory("mobox-extract").toFile();
        File archive=zip(temp,"ok.zip","bin/hello","hello");
        File target=new File(temp,"root");
        RuntimeArchiveExtractor.extractZip(archive,target);
        assertEquals("hello",new String(Files.readAllBytes(new File(target,"bin/hello").toPath()),"UTF-8"));
    }

    @Test public void rejectsParentTraversal() throws Exception {
        File temp=Files.createTempDirectory("mobox-traversal").toFile();
        File archive=zip(temp,"bad.zip","../escape","bad");
        try {
            RuntimeArchiveExtractor.extractZip(archive,new File(temp,"root"));
            fail("Traversal must be rejected");
        } catch (java.io.IOException expected) {
            assertFalse(new File(temp.getParentFile(),"escape").exists());
        }
    }
}

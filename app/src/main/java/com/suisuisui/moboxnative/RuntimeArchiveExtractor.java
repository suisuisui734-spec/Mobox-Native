package com.suisuisui.moboxnative;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Bounded ZIP extractor. It never restores links or archive permissions;
 * every extracted entry is created as a regular file or directory.
 */
public final class RuntimeArchiveExtractor {
    private static final int MAX_ENTRIES = 100000;
    private static final long MAX_TOTAL_BYTES = 8L * 1024 * 1024 * 1024;
    private static final long MAX_ENTRY_BYTES = 2L * 1024 * 1024 * 1024;
    private RuntimeArchiveExtractor() {}

    public static File extractZip(File archive, File destination) throws IOException {
        if (archive == null || !archive.isFile()) throw new IOException("Verified archive is missing");
        if (destination == null) throw new IOException("Missing destination");
        File parent = destination.getCanonicalFile().getParentFile();
        if (parent == null || (!parent.isDirectory() && !parent.mkdirs()))
            throw new IOException("Cannot create extraction parent");
        File staging = new File(parent, destination.getName() + ".staging");
        if (staging.exists() || destination.exists())
            throw new IOException("Extraction target already exists");
        if (!staging.mkdir()) throw new IOException("Cannot create staging directory");

        String root = staging.getCanonicalPath() + File.separator;
        Set<String> names = new HashSet<>();
        int count = 0;
        long total = 0;
        boolean success = false;
        try (ZipInputStream in = new ZipInputStream(new FileInputStream(archive))) {
            ZipEntry entry;
            byte[] buffer = new byte[65536];
            while ((entry = in.getNextEntry()) != null) {
                if (++count > MAX_ENTRIES) throw new IOException("Too many archive entries");
                String name = entry.getName();
                validateName(name);
                if (!names.add(name)) throw new IOException("Duplicate archive entry");
                File out = new File(staging, name).getCanonicalFile();
                if (!out.getPath().startsWith(root)) throw new IOException("Archive path escapes destination");
                if (entry.isDirectory()) {
                    if (!out.isDirectory() && !out.mkdirs()) throw new IOException("Cannot create archive directory");
                } else {
                    File p = out.getParentFile();
                    if (p == null || (!p.isDirectory() && !p.mkdirs())) throw new IOException("Cannot create parent directory");
                    if (out.exists()) throw new IOException("Archive entry collision");
                    long entryBytes = 0;
                    try (FileOutputStream file = new FileOutputStream(out)) {
                        int n;
                        while ((n = in.read(buffer)) != -1) {
                            entryBytes += n; total += n;
                            if (entryBytes > MAX_ENTRY_BYTES || total > MAX_TOTAL_BYTES)
                                throw new IOException("Archive expands beyond configured limit");
                            file.write(buffer, 0, n);
                        }
                        file.getFD().sync();
                    }
                }
                in.closeEntry();
            }
            if (count == 0) throw new IOException("Archive is empty or invalid");
            if (!staging.renameTo(destination)) throw new IOException("Cannot finalize extracted runtime");
            success = true;
            return destination;
        } finally {
            if (!success) deleteTree(staging, parent);
        }
    }

    private static void validateName(String name) throws IOException {
        if (name == null || name.isEmpty() || name.startsWith("/") || name.startsWith("\\")
                || name.indexOf('\\') >= 0 || name.indexOf('\0') >= 0 || name.matches("^[A-Za-z]:.*"))
            throw new IOException("Unsafe archive entry path");
        String[] parts = name.split("/");
        for (String part : parts) {
            if (part.isEmpty() || part.equals(".") || part.equals(".."))
                throw new IOException("Unsafe archive path component");
        }
    }

    private static void deleteTree(File target, File allowedParent) throws IOException {
        String base = allowedParent.getCanonicalPath() + File.separator;
        String path = target.getCanonicalPath();
        if (!path.startsWith(base)) throw new IOException("Refusing to clean outside staging parent");
        if (target.isDirectory()) {
            File[] children = target.listFiles();
            if (children != null) for (File child : children) deleteTree(child, allowedParent);
        }
        if (target.exists() && !target.delete()) throw new IOException("Cannot clean failed extraction");
    }
}

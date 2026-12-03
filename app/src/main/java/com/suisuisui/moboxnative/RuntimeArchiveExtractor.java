package com.suisuisui.moboxnative;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.compressors.zstandard.ZstdCompressorInputStream;
import java.io.*;
import java.nio.file.*;
import java.util.HashSet;
import java.util.Set;

/** Bounded extractors for ZIP and TAR.ZST runtime archives. */
public final class RuntimeArchiveExtractor {
    private static final int MAX_ENTRIES=100000;
    private static final long MAX_TOTAL_BYTES=8L*1024*1024*1024;
    private static final long MAX_ENTRY_BYTES=2L*1024*1024*1024;
    private RuntimeArchiveExtractor() {}

    public static File extractZip(File archive, File destination) throws IOException {
        if (archive==null || !archive.isFile()) throw new IOException("Verified archive is missing");
        return extractInto(destination, root -> {
            try (java.util.zip.ZipInputStream in=new java.util.zip.ZipInputStream(new FileInputStream(archive))) {
                Set<String> names=new HashSet<>(); int count=0; long total=0;
                byte[] buffer=new byte[65536]; java.util.zip.ZipEntry entry;
                while ((entry=in.getNextEntry())!=null) {
                    if (++count>MAX_ENTRIES) throw new IOException("Too many archive entries");
                    String name=validateName(entry.getName(),entry.isDirectory());
                    if (!names.add(name)) throw new IOException("Duplicate archive entry");
                    File out=new File(root.toFile(),name).getCanonicalFile();
                    if (!out.toPath().startsWith(root)) throw new IOException("Archive path escapes destination");
                    if (entry.isDirectory()) {
                        if (!out.isDirectory() && !out.mkdirs()) throw new IOException("Cannot create directory");
                    } else {
                        File p=out.getParentFile();
                        if (p==null || (!p.isDirectory() && !p.mkdirs())) throw new IOException("Cannot create parent");
                        if (out.exists()) throw new IOException("Archive entry collision");
                        long size=0;
                        try (FileOutputStream file=new FileOutputStream(out)) {
                            int n; while ((n=in.read(buffer))!=-1) {
                                size+=n; total+=n; checkSize(size,total); file.write(buffer,0,n);
                            }
                            file.getFD().sync();
                        }
                    }
                    in.closeEntry();
                }
                if (count==0) throw new IOException("Archive is empty or invalid");
            }
        });
    }

    public static File extractTarZstd(File archive, File destination) throws IOException {
        if (archive==null || !archive.isFile()) throw new IOException("Verified archive is missing");
        return extractInto(destination, root -> {
            try (InputStream raw=new BufferedInputStream(new FileInputStream(archive));
                 InputStream zstd=new ZstdCompressorInputStream(raw)) {
                extractTarStream(zstd,root);
            }
        });
    }

    // Package-private TAR entry point also lets JVM tests exercise extraction without native Zstd.
    static File extractTar(File archive, File destination) throws IOException {
        if (archive==null || !archive.isFile()) throw new IOException("Archive is missing");
        return extractInto(destination, root -> {
            try (InputStream raw=new BufferedInputStream(new FileInputStream(archive))) {
                extractTarStream(raw,root);
            }
        });
    }

    private interface Extraction { void run(Path root) throws IOException; }

    private static File extractInto(File destination, Extraction action) throws IOException {
        if (destination==null) throw new IOException("Missing destination");
        File parentFile=destination.getCanonicalFile().getParentFile();
        if (parentFile==null || (!parentFile.isDirectory() && !parentFile.mkdirs()))
            throw new IOException("Cannot create extraction parent");
        Path parent=parentFile.toPath().toRealPath();
        Path target=parent.resolve(destination.getName()).normalize();
        if (!parent.equals(target.getParent())) throw new IOException("Invalid extraction target");
        Path staging=parent.resolve(destination.getName()+".staging");
        if (Files.exists(staging) || Files.exists(target)) throw new IOException("Extraction target already exists");
        Files.createDirectory(staging);
        boolean success=false;
        try {
            action.run(staging.toRealPath());
            Files.move(staging,target);
            success=true;
            return target.toFile();
        } finally {
            if (!success) deleteTree(staging,parent);
        }
    }

    private static void extractTarStream(InputStream source, Path root) throws IOException {
        Set<String> names=new HashSet<>(); int count=0; long total=0;
        byte[] buffer=new byte[65536];
        try (TarArchiveInputStream tar=new TarArchiveInputStream(source)) {
            TarArchiveEntry entry;
            while ((entry=tar.getNextTarEntry())!=null) {
                if (++count>MAX_ENTRIES) throw new IOException("Too many archive entries");
                String name=validateName(entry.getName(),entry.isDirectory());
                if (!names.add(name)) throw new IOException("Duplicate archive entry");
                Path out=root.resolve(name).normalize();
                if (!out.startsWith(root)) throw new IOException("TAR path escapes destination");
                if (entry.isSymbolicLink()) {
                    String link=entry.getLinkName();
                    if (link==null || link.isEmpty() || link.startsWith("/") || link.indexOf('\\')>=0)
                        throw new IOException("Unsafe symbolic link target");
                    Path relative=Paths.get(link);
                    Path resolved=out.getParent().resolve(relative).normalize();
                    if (!resolved.startsWith(root)) throw new IOException("Symbolic link escapes runtime root");
                    Files.createDirectories(out.getParent());
                    Files.createSymbolicLink(out,relative);
                    continue;
                }
                if (entry.isLink() || entry.isCharacterDevice() || entry.isBlockDevice() || entry.isFIFO()
                        || (!entry.isDirectory() && !entry.isFile()))
                    throw new IOException("Unsupported TAR entry type");
                Path safe=out.toFile().getCanonicalFile().toPath();
                if (!safe.startsWith(root)) throw new IOException("TAR path resolves outside runtime root");
                if (entry.isDirectory()) { Files.createDirectories(safe); continue; }
                Files.createDirectories(safe.getParent());
                if (Files.exists(safe)) throw new IOException("TAR entry collision");
                long size=0;
                try (OutputStream file=Files.newOutputStream(safe)) {
                    int n; while ((n=tar.read(buffer))!=-1) {
                        size+=n; total+=n; checkSize(size,total); file.write(buffer,0,n);
                    }
                }
                if ((entry.getMode()&0111)!=0) safe.toFile().setExecutable(true,false);
            }
        }
        if (count==0) throw new IOException("TAR archive is empty or invalid");
    }

    private static void checkSize(long entry,long total) throws IOException {
        if (entry>MAX_ENTRY_BYTES || total>MAX_TOTAL_BYTES) throw new IOException("Archive expands beyond configured limit");
    }
    private static String validateName(String name,boolean directory) throws IOException {
        if (name==null || name.isEmpty() || name.startsWith("/") || name.startsWith("\\")
                || name.indexOf('\\')>=0 || name.indexOf('\0')>=0 || name.matches("^[A-Za-z]:.*"))
            throw new IOException("Unsafe archive entry path");
        // ZIP and TAR directory records conventionally end in '/'. Remove exactly
        // one trailing separator before checking path components and resolving paths.
        if (name.endsWith("/")) {
            if (!directory) throw new IOException("Non-directory archive entry has a trailing separator");
            name=name.substring(0,name.length()-1);
        }
        if (name.isEmpty()) throw new IOException("Unsafe archive entry path");
        for (String part:name.split("/"))
            if (part.isEmpty() || part.equals(".") || part.equals(".."))
                throw new IOException("Unsafe archive path component");
        return name;
    }
    private static void deleteTree(Path target,Path parent) throws IOException {
        if (!target.normalize().startsWith(parent)) throw new IOException("Refusing cleanup outside staging parent");
        if (!Files.exists(target)) return;
        if (Files.isDirectory(target) && !Files.isSymbolicLink(target))
            try (DirectoryStream<Path> children=Files.newDirectoryStream(target)) {
                for (Path child:children) deleteTree(child,parent);
            }
        Files.deleteIfExists(target);
    }
}

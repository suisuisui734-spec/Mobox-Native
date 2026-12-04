package com.suisuisui.moboxnative;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.compressors.zstandard.ZstdCompressorInputStream;
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashSet;
import java.util.Set;

/** Bounded extractors for ZIP and TAR.ZST runtime archives. */
public final class RuntimeArchiveExtractor {
    private static final int MAX_ENTRIES=100000;
    private static final long MAX_TOTAL_BYTES=8L*1024*1024*1024;
    private static final long MAX_ENTRY_BYTES=2L*1024*1024*1024;
    private RuntimeArchiveExtractor() {}

    public static synchronized File extractZip(File archive, File destination) throws IOException {
        if (archive==null || !archive.isFile()) throw new IOException("Verified archive is missing");
        return extractInto(destination, root -> {
            try (java.util.zip.ZipInputStream in=new java.util.zip.ZipInputStream(new FileInputStream(archive))) {
                Set<String> names=new HashSet<>(); int count=0; long total=0;
                byte[] buffer=new byte[65536]; java.util.zip.ZipEntry entry;
                while ((entry=in.getNextEntry())!=null) {
                    if (++count>MAX_ENTRIES) throw new IOException("Too many archive entries");
                    String name=validateName(entry.getName(),entry.isDirectory());
                    if (!names.add(name)) throw new IOException("Duplicate archive entry: "+name);
                    File out=new File(root.toFile(),name).getCanonicalFile();
                    if (!out.toPath().startsWith(root)) throw new IOException("Archive path escapes destination: "+name);
                    try {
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
                    } catch (IOException error) {
                        throw new IOException("ZIP extraction failed at "+name+": "+error.getMessage(),error);
                    }
                    in.closeEntry();
                }
                if (count==0) throw new IOException("Archive is empty or invalid");
            }
        });
    }

    public static synchronized File extractTarZstd(File archive, File destination) throws IOException {
        if (archive==null || !archive.isFile()) throw new IOException("Verified archive is missing");
        return extractInto(destination, root -> {
            try (InputStream raw=new BufferedInputStream(new FileInputStream(archive));
                 InputStream zstd=new ZstdCompressorInputStream(raw)) {
                extractTarStream(zstd,root);
            }
        });
    }

    // Package-private TAR entry point also lets JVM tests exercise extraction without native Zstd.
    static synchronized File extractTar(File archive, File destination) throws IOException {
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
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Extraction target already exists: "+target);
        // A process may have been killed while extracting. The staging directory
        // is private to this app and is safe to discard before a serialized retry.
        if (Files.exists(staging, LinkOption.NOFOLLOW_LINKS)) deleteTree(staging,parent);
        Files.createDirectory(staging);
        boolean success=false;
        try {
            action.run(staging.toRealPath());
            Files.move(staging,target);
            success=true;
            return target.toFile();
        } catch (IOException error) {
            throw new IOException("Runtime archive extraction failed: "+error.getMessage(),error);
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
                if (!names.add(name)) throw new IOException("Duplicate TAR archive entry: "+name);
                Path out=root.resolve(name).normalize();
                if (!out.startsWith(root)) throw new IOException("TAR path escapes destination: "+name);
                try {
                    if (entry.isSymbolicLink()) {
                        createSafeGuestSymlink(root,out,entry.getLinkName(),name);
                        continue;
                    }
                    if (entry.isLink() || entry.isCharacterDevice() || entry.isBlockDevice() || entry.isFIFO()
                            || (!entry.isDirectory() && !entry.isFile()))
                        throw new IOException("Unsupported TAR entry type");
                    Path safe=out.toFile().getCanonicalFile().toPath();
                    if (!safe.startsWith(root)) throw new IOException("TAR path resolves outside runtime root");
                    if (entry.isDirectory()) { Files.createDirectories(safe); continue; }
                    Files.createDirectories(safe.getParent());
                    if (Files.exists(safe,LinkOption.NOFOLLOW_LINKS)) throw new IOException("TAR entry collision");
                    long size=0;
                    try (OutputStream file=Files.newOutputStream(safe,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE)) {
                        int n; while ((n=tar.read(buffer))!=-1) {
                            size+=n; total+=n; checkSize(size,total); file.write(buffer,0,n);
                        }
                    }
                    if ((entry.getMode()&0111)!=0) safe.toFile().setExecutable(true,false);
                } catch (IOException error) {
                    throw new IOException("TAR extraction failed at "+out+": "+error.getMessage(),error);
                }
            }
        }
        if (count==0) throw new IOException("TAR archive is empty or invalid");
    }

    /**
     * TAR archives for Linux guests sometimes store absolute links such as
     * /var/run. Those paths are guest-root absolute, not Android host absolute.
     * Rebase them into this extracted root and store a relative link so it remains
     * valid after the staging directory is atomically renamed to its final path.
     */
    private static void createSafeGuestSymlink(Path root, Path linkPath, String target, String entryName)
            throws IOException {
        if (target == null || target.isEmpty() || target.indexOf('\\\\') >= 0 || target.indexOf('\\0') >= 0) {
            throw new IOException("Invalid symbolic link target");
        }

        Path targetPath;
        try {
            Path raw = Paths.get(target);
            if (raw.isAbsolute()) {
                String guestPath = target;
                while (guestPath.startsWith("/")) guestPath = guestPath.substring(1);
                targetPath = root.resolve(guestPath).normalize();
            } else {
                targetPath = linkPath.getParent().resolve(raw).normalize();
            }
        } catch (InvalidPathException invalid) {
            throw new IOException("Invalid symbolic link target", invalid);
        }
        if (!targetPath.startsWith(root) || targetPath.equals(linkPath)) {
            throw new IOException("Symbolic link escapes runtime root or points to itself");
        }

        // A previous guest symlink may alias an ancestor (for example /var -> /usr/var).
        // Resolve the physical parent before computing the relative target: the link is
        // created in that real directory, not in the lexical alias path from the TAR.
        try {
            Files.createDirectories(linkPath.getParent());
            Path actualParent = linkPath.getParent().toRealPath();
            if (!actualParent.startsWith(root)) {
                throw new IOException("Symbolic link parent resolves outside runtime root");
            }

            // Resolve any existing symlink components in the target as well. getCanonicalFile
            // also handles a not-yet-created final target while resolving existing ancestors.
            Path actualTarget = targetPath.toFile().getCanonicalFile().toPath();
            if (!actualTarget.startsWith(root)) {
                throw new IOException("Symbolic link target resolves outside runtime root");
            }

            Path actualLink = actualParent.resolve(linkPath.getFileName()).normalize();
            if (!actualLink.startsWith(root) || actualTarget.equals(actualLink)) {
                throw new IOException("Symbolic link escapes runtime root or points to itself");
            }
            if (Files.exists(actualLink, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Symbolic link destination already exists");
            }

            Path relative = actualParent.relativize(actualTarget);
            Files.createSymbolicLink(actualLink, relative);
        } catch (InvalidPathException invalid) {
            throw new IOException("Invalid symbolic link path", invalid);
        }
    }

    private static void checkSize(long entry,long total) throws IOException {
        if (entry>MAX_ENTRY_BYTES || total>MAX_TOTAL_BYTES)
            throw new IOException("Archive expands beyond configured limit");
    }

    private static String validateName(String name,boolean directory) throws IOException {
        if (name==null || name.isEmpty() || name.startsWith("/") || name.startsWith("\\")
                || name.indexOf('\\')>=0 || name.indexOf('\0')>=0 || name.matches("^[A-Za-z]:.*"))
            throw new IOException("Unsafe archive entry path: "+name);
        if (name.endsWith("/")) {
            if (!directory) throw new IOException("Non-directory archive entry has a trailing separator: "+name);
            name=name.substring(0,name.length()-1);
        }
        if (name.isEmpty()) throw new IOException("Unsafe archive entry path");
        for (String part:name.split("/"))
            if (part.isEmpty() || part.equals(".") || part.equals(".."))
                throw new IOException("Unsafe archive path component: "+name);
        return name;
    }

    private static void deleteTree(Path target,Path parent) throws IOException {
        Path normalized=target.toAbsolutePath().normalize();
        if (!normalized.startsWith(parent) || normalized.equals(parent))
            throw new IOException("Refusing cleanup outside staging parent");
        if (!Files.exists(normalized,LinkOption.NOFOLLOW_LINKS)) return;
        Files.walkFileTree(normalized,new SimpleFileVisitor<Path>() {
            @Override public FileVisitResult visitFile(Path file,BasicFileAttributes attrs) throws IOException {
                Files.deleteIfExists(file);
                return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult postVisitDirectory(Path dir,IOException error) throws IOException {
                if (error!=null) throw error;
                Files.deleteIfExists(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}

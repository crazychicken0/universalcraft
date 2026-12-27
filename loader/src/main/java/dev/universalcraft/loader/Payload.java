package dev.universalcraft.loader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * The files the loader jar carries inside it: UniversalCraft's mod jar, Fabric API and the converter, listed with their
 * hashes in {@code universalcraft-payload/index.txt} ({@code sha256<tab>path}). They are unpacked into the layout that
 * {@code -Duc.home} points at. A file that is already there with the right hash is left alone; any other is written to a
 * temporary name first and then moved, so that a stopped start never leaves half a jar.
 */
final class Payload {
    static final String ROOT = "universalcraft-payload/";

    record Entry(String sha256, String path) { }

    private Payload() { }

    /** The list of what the loader on this class loader carries; empty when it carries nothing. */
    static List<Entry> index(ClassLoader from) throws IOException {
        List<Entry> out = new ArrayList<>();
        try (InputStream in = from.getResourceAsStream(ROOT + "index.txt")) {
            if (in == null) return out;
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (line.isBlank()) continue;
                String[] f = line.split("\t");
                if (f.length != 2 || f[1].contains("..") || f[1].startsWith("/") || f[1].contains(":")) throw new IOException("bad payload list line: " + line);
                out.add(new Entry(f[0], f[1]));
            }
        }
        return out;
    }

    /** Puts every listed file under {@code home}. Returns how many had to be written. */
    static int unpack(ClassLoader from, List<Entry> entries, Path home) throws IOException {
        int written = 0;
        Set<Path> wanted = new HashSet<>(), folders = new HashSet<>();
        for (Entry e : entries) {
            Path to = home.resolve(e.path());
            wanted.add(to);
            folders.add(to.getParent());
            if (matches(to, e.sha256())) continue;
            Files.createDirectories(to.getParent());
            Path part = Files.createTempFile(to.getParent(), "unpack-", ".part");
            try {
                try (InputStream in = from.getResourceAsStream(ROOT + e.path())) {
                    if (in == null) throw new IOException("the loader jar has no " + e.path());
                    Files.copy(in, part, StandardCopyOption.REPLACE_EXISTING);
                }
                if (!matches(part, e.sha256())) throw new IOException(e.path() + " in the loader jar does not have the listed hash; download the loader again");
                move(part, to, e.sha256());
                written++;
            } finally {
                Files.deleteIfExists(part);
            }
        }
        // A jar of an earlier build of the same version would be loaded beside the new one: this folder is ours alone.
        for (Path folder : folders) {
            try (Stream<Path> s = Files.list(folder)) {
                for (Path p : s.filter(p -> p.toString().endsWith(".jar") && !wanted.contains(p)).toList()) Files.delete(p);
            }
        }
        return written;
    }

    private static void move(Path part, Path to, String sha256) throws IOException {
        try {
            Files.move(part, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(part, to, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            // another game with the same folder may have just written it and still hold it open
            if (!matches(to, sha256)) throw e;
        }
    }

    static boolean matches(Path file, String sha256) throws IOException {
        if (!Files.isRegularFile(file)) return false;
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) md.update(buf, 0, n);
            return HexFormat.of().formatHex(md.digest()).equals(sha256);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

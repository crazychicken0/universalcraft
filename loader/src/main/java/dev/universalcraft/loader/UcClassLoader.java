// Parts follow Fabric Loader's Knot class loader (KnotClassDelegate, Apache-2.0), Copyright 2016 FabricMC.
// Changed for UniversalCraft. See THIRD-PARTY.md.
package dev.universalcraft.loader;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.impl.game.GameProvider;
import net.fabricmc.loader.impl.transformer.FabricTransformer;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.CodeSource;
import java.security.SecureClassLoader;
import java.security.cert.Certificate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

/**
 * UniversalCraft's game class loader. Child-first for its code sources (the game, its libraries once unlocked, and
 * mods), with the game provider's parent isolation and early prefix limits. Every class goes through the chain
 * entrypoint patch → Fabric transformer (environment stripping, class tweakers) → [UC hooks, M3] → Mixin.
 */
final class UcClassLoader extends SecureClassLoader {
    static { registerAsParallelCapable(); }
    private static final ClassLoader PLATFORM = ClassLoader.getPlatformClassLoader();

    private static final class Finder extends URLClassLoader {
        Finder() { super(new URL[0], null); }
        @Override public void addURL(URL u) { super.addURL(u); }
    }

    private final Finder finder = new Finder();
    private final ClassLoader parent;
    private final GameProvider provider;
    private final EnvType envType;
    private final boolean dev;
    private volatile IMixinTransformer mixin;
    private final Set<Path> codeSources = ConcurrentHashMap.newKeySet();
    private volatile Set<Path> validParent;
    private final Map<Path, String[]> allowedPrefixes = new ConcurrentHashMap<>();
    private final Set<String> parentSourced = ConcurrentHashMap.newKeySet();
    private final Map<Path, CodeSource> sources = new ConcurrentHashMap<>();
    private final Map<Path, Optional<Manifest>> manifests = new ConcurrentHashMap<>();

    UcClassLoader(UcLauncher launcher, GameProvider provider, EnvType envType, ClassLoader parent) {
        super("universalcraft", new ClassLoader(null) { });
        this.parent = parent;
        this.provider = provider;
        this.envType = envType;
        this.dev = launcher.isDevelopment();
    }

    void setMixin(IMixinTransformer t) { mixin = t; }

    void addCodeSource(Path p) {
        p = norm(p);
        if (!codeSources.add(p)) return;
        try { finder.addURL(p.toUri().toURL()); } catch (MalformedURLException e) { throw new IllegalStateException(e); }
    }

    void setAllowedPrefixes(Path p, String... prefixes) {
        if (prefixes.length == 0) allowedPrefixes.remove(norm(p)); else allowedPrefixes.put(norm(p), prefixes);
    }

    void setValidParentClassPath(Collection<Path> paths) {
        Set<Path> s = new HashSet<>();
        for (Path p : paths) s.add(norm(p));
        validParent = s;
    }

    boolean isLoaded(String name) { synchronized (getClassLoadingLock(name)) { return findLoadedClass(name) != null; } }

    Class<?> loadIntoTarget(String name) throws ClassNotFoundException {
        synchronized (getClassLoadingLock(name)) {
            Class<?> c = findLoadedClass(name);
            if (c == null) c = tryLoad(name, true);
            if (c == null) throw new ClassNotFoundException("can't find class " + name);
            resolveClass(c);
            return c;
        }
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        synchronized (getClassLoadingLock(name)) {
            Class<?> c = findLoadedClass(name);
            if (c == null) {
                if (name.startsWith("java.")) c = PLATFORM.loadClass(name);
                else if (name.startsWith("dev.universalcraft.loader.")) c = parent.loadClass(name); // the host itself
                else {
                    c = tryLoad(name, false);
                    if (c == null) {
                        String file = name.replace('.', '/') + ".class";
                        URL u = parent.getResource(file);
                        if (u == null) c = platformOrStandIn(name);
                        else if (!validParentUrl(u, file)) throw new ClassNotFoundException("can't load class " + name + " at " + source(u, file) + " as it hasn't been exposed to the game (yet?)");
                        else c = parent.loadClass(name);
                    }
                }
            }
            if (resolve) resolveClass(c);
            return c;
        }
    }

    /**
     * A forced mod may name game or loader classes that are gone; the converter stores an empty stand-in for each in the
     * mod's jar. It is only defined here, after every other place has been searched, so it never hides a real class.
     */
    private Class<?> platformOrStandIn(String name) throws ClassNotFoundException {
        try {
            return PLATFORM.loadClass(name);
        } catch (ClassNotFoundException e) {
            URL u = finder.findResource("META-INF/universalcraft/standins/" + name.replace('.', '/') + ".class");
            if (u == null) throw e;
            byte[] b;
            try (InputStream in = u.openStream()) {
                b = in.readAllBytes();
            } catch (IOException x) {
                throw e;
            }
            Main.log("stand-in for the missing class " + name);
            definePackageOf(name);
            return defineClass(name, b, 0, b.length, (CodeSource) null);
        }
    }

    private void definePackageOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot <= 0) return;
        String pkg = name.substring(0, dot);
        if (getDefinedPackage(pkg) == null) try { definePackage(pkg, null, null, null, null, null, null, null); } catch (IllegalArgumentException e) { if (getDefinedPackage(pkg) == null) throw e; }
    }

    private Class<?> tryLoad(String name, boolean allowFromParent) throws ClassNotFoundException {
        if (name.startsWith("java.")) return null;
        if (!allowedPrefixes.isEmpty()) {
            String file = name.replace('.', '/') + ".class";
            URL u = finder.getResource(file);
            if (u != null && regular(u)) {
                String[] pre = allowedPrefixes.get(source(u, file));
                if (pre != null && Arrays.stream(pre).noneMatch(name::startsWith)) throw new ClassNotFoundException("class " + name + " is currently restricted from being loaded");
            }
        }
        if (!allowFromParent && !parentSourced.isEmpty()) {
            int pos = name.length();
            while ((pos = name.lastIndexOf('$', pos - 1)) > 0) if (parentSourced.contains(name.substring(0, pos))) { allowFromParent = true; break; }
        }
        byte[] b = postMixinBytes(name, allowFromParent);
        if (b == null) return null;
        Class<?> existing = findLoadedClass(name);
        if (existing != null) return existing;
        if (allowFromParent) parentSourced.add(name);
        definePackageOf(name);
        return defineClass(name, b, 0, b.length, codeSource(name));
    }

    private byte[] postMixinBytes(String name, boolean allowFromParent) {
        byte[] b = preMixinBytes(name, allowFromParent);
        IMixinTransformer t = mixin;
        if (t == null || !transformable(name)) return b;   // b == null still goes to Mixin: it generates synthetic classes
        try { return t.transformClassBytes(name, name, b); }
        catch (Throwable e) { throw new RuntimeException("Mixin transformation of " + name + " failed", e); }
    }

    byte[] preMixinBytes(String name, boolean allowFromParent) {
        name = name.replace('/', '.');
        try {
            if (mixin == null || !transformable(name)) return rawBytes(name, allowFromParent);
            byte[] in = provider.getEntrypointTransformer().transform(name);
            if (in == null) in = rawBytes(name, allowFromParent);
            return in == null ? null : FabricTransformer.transform(dev, envType, name, in);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load class file for '" + name + "'!", e);
        }
    }

    private static boolean transformable(String name) { return !name.startsWith("org.apache.logging.log4j"); }

    byte[] rawBytes(String name, boolean allowFromParent) throws IOException {
        String file = name.replace('.', '/') + ".class";
        URL u = finder.findResource(file);
        if (u == null) {
            if (!allowFromParent) return null;
            u = parent.getResource(file);
            if (u == null || !validParentUrl(u, file)) return null;
        }
        try (InputStream in = u.openStream()) { return in.readAllBytes(); }
    }

    private boolean validParentUrl(URL u, String file) {
        if (u == null) return false;
        if (!regular(u)) return true;
        Path src = source(u, file);
        Set<Path> valid = validParent;
        if (valid != null) return valid.contains(src) || PLATFORM.getResource(file) != null || src.equals(selfJar());
        return !codeSources.contains(src);
    }

    private static Path self;
    private static Path selfJar() {
        if (self == null) try { self = norm(Paths.get(UcClassLoader.class.getProtectionDomain().getCodeSource().getLocation().toURI())); } catch (URISyntaxException e) { throw new IllegalStateException(e); }
        return self;
    }

    private CodeSource codeSource(String name) {
        String file = name.replace('.', '/') + ".class";
        URL u = finder.getResource(file);
        if (u == null || !regular(u)) return null;
        return sources.computeIfAbsent(source(u, file), p -> {
            try { return new CodeSource(p.toUri().toURL(), (Certificate[]) null); } catch (MalformedURLException e) { throw new IllegalStateException(e); }
        });
    }

    Manifest manifest(Path p) {
        return manifests.computeIfAbsent(norm(p), q -> {
            if (!q.toString().endsWith(".jar")) return Optional.empty();
            try (JarFile jf = new JarFile(q.toFile())) { return Optional.ofNullable(jf.getManifest()); } catch (IOException e) { return Optional.empty(); }
        }).orElse(null);
    }

    private static boolean regular(URL u) { return u.getProtocol().equals("file") || u.getProtocol().equals("jar"); }

    private static Path source(URL u, String file) {
        try {
            String s = u.toString();
            if (s.startsWith("jar:")) return norm(Paths.get(new URL(s.substring(4, s.lastIndexOf("!/"))).toURI()));
            Path p = Paths.get(u.toURI());
            for (int i = file.split("/").length; i > 0; i--) p = p.getParent();
            return norm(p);
        } catch (MalformedURLException | URISyntaxException e) {
            throw new IllegalStateException("bad code source " + u, e);
        }
    }

    private static Path norm(Path p) {
        try { return p.toRealPath(); } catch (IOException e) { return p.toAbsolutePath().normalize(); }
    }

    @Override public URL getResource(String name) {
        URL u = finder.getResource(name);
        if (u == null) { u = parent.getResource(name); if (u != null && !validParentUrl(u, name)) u = null; }
        return u;
    }

    @Override public InputStream getResourceAsStream(String name) {
        URL u = getResource(name);
        try { return u == null ? null : u.openStream(); } catch (IOException e) { return null; }
    }

    @Override public Enumeration<URL> getResources(String name) throws IOException {
        List<URL> all = new ArrayList<>(Collections.list(finder.getResources(name)));
        for (URL u : Collections.list(parent.getResources(name))) if (validParentUrl(u, name)) all.add(u);
        return Collections.enumeration(all);
    }

    @Override protected URL findResource(String name) { return finder.findResource(name); }
    @Override protected Enumeration<URL> findResources(String name) throws IOException { return finder.findResources(name); }
}

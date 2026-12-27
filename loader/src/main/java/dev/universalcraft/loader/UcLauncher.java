package dev.universalcraft.loader;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.fabricmc.loader.impl.FabricLoaderImpl;
import net.fabricmc.loader.impl.FormattedException;
import net.fabricmc.loader.impl.game.GameProvider;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;
import net.fabricmc.loader.impl.launch.FabricMixinBootstrap;
import net.fabricmc.loader.impl.util.log.Log;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.jar.Manifest;

/**
 * UniversalCraft's launcher for the Fabric layer. Fabric Loader (Apache-2.0) is used as a library for mod discovery,
 * entrypoints, class tweakers and its Minecraft game provider; UniversalCraft owns the launch, the class path and the
 * class loader ({@link UcClassLoader}). This takes the place Knot has in a Fabric install.
 */
final class UcLauncher extends FabricLauncherBase {
    private final Map<String, Object> properties = new HashMap<>();
    private final List<Path> classPath = new ArrayList<>();
    private final EnvType envType;
    private GameProvider provider;
    private UcClassLoader classLoader;
    private volatile boolean unlocked;

    UcLauncher(EnvType envType) { this.envType = envType; }

    void launch(String[] args) {
        setupUncaughtExceptionHandler();
        try {
            setProperties(properties);
            for (String e : System.getProperty("java.class.path").split(File.pathSeparator)) {
                Path p = Paths.get(e);
                if (Files.exists(p)) classPath.add(p.toAbsolutePath().normalize());
            }
            provider = findProvider(args);
            Log.finishBuiltinConfig();
            Main.log("game " + provider.getGameName() + " " + provider.getRawGameVersion() + ", Fabric layer: Fabric Loader " + FabricLoaderImpl.VERSION + " as a library");

            // --gameDir, else the working directory
            Path gameDir = provider.getLaunchDirectory().toAbsolutePath().normalize();
            Path mods = gameDir.resolve("mods");
            Main.log("environment " + envType + ", game directory " + gameDir);
            ClientFiles files;
            try {
                ModScan.report(mods);
                files = ClientFiles.find(provider.getRawGameVersion(), gameDir, mods, envType == EnvType.CLIENT);
            } catch (IOException e) {
                throw Main.fail("cannot read or prepare the mod files: " + e);
            }
            files.mods().forEach(Main::addMod);
            try {
                Translator.run(gameDir, provider.getRawGameVersion(), files, envType);
            } catch (IOException | InterruptedException e) {
                Main.error("translate: failed, continuing without translated mods: " + e);
            }
            try {
                NativeMods.run(gameDir);
            } catch (IOException e) {
                Main.error("native: failed, continuing without UniversalCraft mods: " + e);
            }

            classLoader = new UcClassLoader(this, provider, envType, UcLauncher.class.getClassLoader());
            Thread.currentThread().setContextClassLoader(classLoader);

            FabricLoaderImpl loader = FabricLoaderImpl.INSTANCE;
            loader.setGameProvider(provider);
            provider.initialize(this);
            loader.load();
            loader.freeze();
            loader.loadClassTweakers();
            FabricMixinBootstrap.init(envType, loader);
            FabricLauncherBase.finishMixinBootstrapping();
            classLoader.setMixin(mixinTransformer());
            provider.unlockClassPath(this);
            unlocked = true;
            Main.log(loader.getAllMods().size() + " mods (Fabric layer), class loader " + classLoader.getName());

            try {
                loader.invokeEntrypoints("preLaunch", PreLaunchEntrypoint.class, PreLaunchEntrypoint::onPreLaunch);
            } catch (RuntimeException e) {
                throw FormattedException.ofLocalized("exception.initializerFailure", e);
            }
            if (Main.dryRun()) DryRun.run(loader, classLoader, provider.getEntrypoint(), envType, gameDir);
            Main.log("starting " + provider.getEntrypoint() + " through " + classLoader.getName());
            provider.launch(classLoader);
        } catch (FormattedException e) {
            Main.error("the game could not start: " + e.getMessage() + (e.getCause() == null ? "" : " (" + e.getCause() + ")"));
            System.out.flush();
            handleFormattedException(e);
        }
    }

    private GameProvider findProvider(String[] args) {
        List<String> tried = new ArrayList<>();
        for (GameProvider p : ServiceLoader.load(GameProvider.class, UcLauncher.class.getClassLoader())) {
            if (!p.isEnabled()) continue;
            if (p.locateGame(this, args)) return p;
            tried.add(p.getGameName());
        }
        throw new RuntimeException("no game provider could locate the game (tried " + tried + ")");
    }

    /** Fabric's Mixin service receives the transformer through IMixinService.offer; it keeps it package-private. */
    private static IMixinTransformer mixinTransformer() {
        try {
            Class<?> svc = Class.forName("net.fabricmc.loader.impl.launch.knot.MixinServiceKnot");
            Method m = svc.getDeclaredMethod("getTransformer");
            m.setAccessible(true);
            IMixinTransformer t = (IMixinTransformer) m.invoke(null);
            if (t == null) throw new IllegalStateException("mixin transformer unavailable");
            return t;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override public List<Path> getClassPath() { return classPath; }
    @Override public void addToClassPath(Path path, String... allowedPrefixes) { classLoader.setAllowedPrefixes(path, allowedPrefixes); classLoader.addCodeSource(path); }
    @Override public void setAllowedPrefixes(Path path, String... prefixes) { classLoader.setAllowedPrefixes(path, prefixes); }
    @Override public void setValidParentClassPath(Collection<Path> paths) { classLoader.setValidParentClassPath(paths); }
    @Override public EnvType getEnvironmentType() { return envType; }
    @Override public boolean isClassLoaded(String name) { return classLoader.isLoaded(name); }
    @Override public Class<?> loadIntoTarget(String name) throws ClassNotFoundException { return classLoader.loadIntoTarget(name); }
    @Override public InputStream getResourceAsStream(String name) { return classLoader.getResourceAsStream(name); }
    @Override public ClassLoader getTargetClassLoader() { return classLoader; }
    @Override public Manifest getManifest(Path originPath) { return classLoader.manifest(originPath); }
    @Override public String getEntrypoint() { return provider.getEntrypoint(); }

    @Override
    public byte[] getClassByteArray(String name, boolean runTransformers) throws IOException {
        if (!unlocked) throw new IllegalStateException("early getClassByteArray access");
        return runTransformers ? classLoader.preMixinBytes(name, true) : classLoader.rawBytes(name, true);
    }
}

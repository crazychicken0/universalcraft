package net.minecraftforge.fml;

import dev.universalcraft.forge.ForgeMods;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

import java.util.function.BiPredicate;
import java.util.function.Supplier;

public class ModLoadingContext {
    private static final ThreadLocal<ModLoadingContext> CONTEXT = ThreadLocal.withInitial(ModLoadingContext::new);

    private ModContainer activeContainer;

    public static ModLoadingContext get() {
        return CONTEXT.get();
    }

    public void setActiveContainer(ModContainer container) {
        activeContainer = container;
    }

    /** Outside loading this is Minecraft itself, as in Forge. */
    public ModContainer getActiveContainer() {
        return activeContainer == null ? ForgeMods.all().get("minecraft") : activeContainer;
    }

    public ModContainer getContainer() {
        return getActiveContainer();
    }

    public String getActiveNamespace() {
        return activeContainer == null ? "minecraft" : activeContainer.getNamespace();
    }

    public <T extends Record & IExtensionPoint<T>> void registerExtensionPoint(Class<? extends IExtensionPoint<T>> point, Supplier<T> extension) {
        getContainer().registerExtensionPoint(point, extension);
    }

    public void registerDisplayTest(IExtensionPoint.DisplayTest test) {
        registerDisplayTest(() -> test);
    }

    public void registerDisplayTest(Supplier<IExtensionPoint.DisplayTest> test) {
        getContainer().registerExtensionPoint(IExtensionPoint.DisplayTest.class, test);
    }

    public void registerDisplayTest(String version, BiPredicate<String, Boolean> remoteVersionTest) {
        registerDisplayTest(new IExtensionPoint.DisplayTest(version, remoteVersionTest));
    }

    public void registerDisplayTest(Supplier<String> version, BiPredicate<String, Boolean> remoteVersionTest) {
        registerDisplayTest(new IExtensionPoint.DisplayTest(version, remoteVersionTest));
    }

    public void registerConfig(ModConfig.Type type, IConfigSpec<?> spec) {
        registerConfig(type, spec, defaultName(type));
    }

    public void registerConfig(ModConfig.Type type, IConfigSpec<?> spec, String fileName) {
        ForgeMods.addConfig(new ModConfig(type, spec, getContainer(), fileName));
    }

    private String defaultName(ModConfig.Type type) {
        return getContainer().getModId() + "-" + type.extension() + ".toml";
    }

    @SuppressWarnings("unchecked")
    public <T> T extension() {
        return (T) net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get();
    }
}

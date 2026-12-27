package net.neoforged.fml;

import dev.universalcraft.neo.NeoMods;

import java.util.function.Supplier;

public class ModLoadingContext {
    private static final ThreadLocal<ModLoadingContext> CONTEXT = ThreadLocal.withInitial(ModLoadingContext::new);
    private ModContainer active;

    public static ModLoadingContext get() {
        return CONTEXT.get();
    }

    public void setActiveContainer(ModContainer container) {
        active = container;
    }

    /** Outside loading this is Minecraft itself, as in NeoForge. */
    public ModContainer getActiveContainer() {
        return active == null ? NeoMods.containers().get("minecraft") : active;
    }

    public String getActiveNamespace() {
        return active == null ? "minecraft" : active.getNamespace();
    }

    public <T extends IExtensionPoint> void registerExtensionPoint(Class<T> point, Supplier<T> extension) {
        getActiveContainer().registerExtensionPoint(point, extension);
    }

    /** Not part of NeoForge. */
    public ModContainer current() {
        return active;
    }
}

package net.minecraftforge.fml;

import net.minecraftforge.forgespi.language.IModInfo;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public abstract class ModContainer {
    protected final String modId;
    protected final String namespace;
    protected final IModInfo modInfo;
    private final Map<Class<?>, Supplier<?>> extensionPoints = new HashMap<>();

    public ModContainer(IModInfo info) {
        this.modInfo = info;
        this.modId = info.getModId();
        this.namespace = info.getNamespace();
    }

    public final String getModId() {
        return modId;
    }

    public final String getNamespace() {
        return namespace;
    }

    public IModInfo getModInfo() {
        return modInfo;
    }

    @SuppressWarnings("unchecked")
    public <T extends Record> Optional<T> getCustomExtension(Class<? extends IExtensionPoint<T>> point) {
        Supplier<?> s = extensionPoints.get(point);
        return s == null ? Optional.empty() : Optional.ofNullable((T) s.get());
    }

    public <T extends Record & IExtensionPoint<T>> void registerExtensionPoint(Class<? extends IExtensionPoint<T>> point, Supplier<T> extension) {
        extensionPoints.put(point, extension);
    }

    public void addConfig(net.minecraftforge.fml.config.ModConfig config) {
        dev.universalcraft.forge.ForgeMods.addConfig(config);
    }

    public void dispatchConfigEvent(net.minecraftforge.fml.config.IConfigEvent event) {
        if (this instanceof net.minecraftforge.fml.javafmlmod.FMLModContainer mod) mod.getEventBus().post((net.minecraftforge.eventbus.api.Event) event);
    }

    public abstract boolean matches(Object mod);

    public abstract Object getMod();
}

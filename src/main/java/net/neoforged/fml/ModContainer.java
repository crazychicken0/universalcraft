package net.neoforged.fml;

import dev.universalcraft.neo.NeoConfigs;
import dev.universalcraft.neo.NeoMods;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforgespi.language.IModInfo;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public abstract class ModContainer {
    protected final String modId;
    protected final String namespace;
    protected final IModInfo modInfo;
    protected final Map<Class<? extends IExtensionPoint>, Supplier<?>> extensionPoints = new ConcurrentHashMap<>();

    public ModContainer(IModInfo info) {
        modInfo = info;
        modId = namespace = info.getModId();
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
    public <T extends IExtensionPoint> Optional<T> getCustomExtension(Class<T> point) {
        return Optional.ofNullable((T) extensionPoints.getOrDefault(point, () -> null).get());
    }

    public <T extends IExtensionPoint> void registerExtensionPoint(Class<T> point, T extension) {
        extensionPoints.put(point, () -> extension);
    }

    public <T extends IExtensionPoint> void registerExtensionPoint(Class<T> point, Supplier<T> extension) {
        extensionPoints.put(point, extension);
    }

    public void registerConfig(ModConfig.Type type, IConfigSpec spec) {
        registerConfig(type, spec, modId + "-" + type.extension() + ".toml");
    }

    public void registerConfig(ModConfig.Type type, IConfigSpec spec, String fileName) {
        NeoConfigs.add(new ModConfig(type, spec, this, fileName));
    }

    /** Null for a mod that is not a converted NeoForge mod. */
    public abstract IEventBus getEventBus();

    public final <T extends Event & IModBusEvent> void acceptEvent(T event) {
        IEventBus bus = getEventBus();
        if (bus != null) NeoMods.as(this, () -> bus.post(event));
    }

    public final <T extends Event & IModBusEvent> void acceptEvent(EventPriority phase, T event) {
        IEventBus bus = getEventBus();
        if (bus != null) NeoMods.as(this, () -> bus.post(phase, event));
    }
}

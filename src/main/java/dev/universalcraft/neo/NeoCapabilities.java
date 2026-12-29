package dev.universalcraft.neo;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.event.IModBusEvent;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

/**
 * Has the mods register their capability providers, after NeoForge's own for vanilla containers, when the mods brought
 * NeoForge's capability classes with them. NeoForge's fallbacks for buckets and the like are not registered.
 */
final class NeoCapabilities {
    private NeoCapabilities() { }

    @SuppressWarnings("unchecked")
    static <T extends Event & IModBusEvent> void register() {
        ClassLoader loader = NeoCapabilities.class.getClassLoader();
        try {
            Class<?> type = Class.forName("net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent", true, loader);
            Constructor<?> made = type.getDeclaredConstructor();
            made.setAccessible(true);
            Object event = made.newInstance();
            Class.forName("net.neoforged.neoforge.capabilities.CapabilityHooks", true, loader)
                    .getMethod("registerVanillaProviders", type).invoke(null, event);
            ModLoader.postEventWrapContainerInModOrder((T) event);
        } catch (ClassNotFoundException e) {
            // No converted mod asked for capabilities, or there was no NeoForge jar to take them from.
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Registering capabilities failed", e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Registering capabilities failed", e);
        }
    }
}

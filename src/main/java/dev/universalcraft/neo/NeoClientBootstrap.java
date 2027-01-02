package dev.universalcraft.neo;

import net.fabricmc.api.ClientModInitializer;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Client setup, after every mod's common setup. */
public final class NeoClientBootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (NeoMods.converted().isEmpty()) return;
        NeoPayloadRegistry.registerClient();
        NeoMods.post(mod -> new net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent());
        registerEntityRenderers();
        registerParticles();
        registerMenuScreens();
        NeoMods.post(FMLClientSetupEvent::new);
        registerFluidModels();
        // Mods such as Zeta subscribe to layer registration during client setup, so post it after that.
        registerLayerDefinitions();
        NeoBootstrap.finish();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_LOAD.register(
                (entity, level) -> NeoGameEvents.postEntityJoin(entity, level, false));
    }

    /** The shim is in the 26.4 module, which this one cannot name. */
    private static void registerFluidModels() {
        try {
            Class.forName("dev.universalcraft.shim.NeoFluidModels").getMethod("register").invoke(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            System.err.println("UniversalCraft: NeoForge fluids get no textures: " + e);
        }
    }

    /** NeoForge's EntityRenderersEvent.RegisterLayerDefinitions, when the carried library has it. */
    private static void registerLayerDefinitions() {
        try {
            var ctor = Class.forName("net.neoforged.neoforge.client.event.EntityRenderersEvent$RegisterLayerDefinitions").getConstructor();
            NeoMods.post(mod -> {
                try {
                    return (net.neoforged.bus.api.Event & net.neoforged.fml.event.IModBusEvent) ctor.newInstance();
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
        } catch (ClassNotFoundException e) {
            // no mod asked for it
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    /** NeoForge's EntityRenderersEvent.RegisterRenderers, when the carried library has it. */
    private static void registerEntityRenderers() {
        try {
            var ctor = Class.forName("net.neoforged.neoforge.client.event.EntityRenderersEvent$RegisterRenderers").getConstructor();
            NeoMods.post(mod -> {
                try {
                    return (net.neoforged.bus.api.Event & net.neoforged.fml.event.IModBusEvent) ctor.newInstance();
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
        } catch (ClassNotFoundException e) {
            // no mod asked for it
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    /** NeoForge's RegisterMenuScreensEvent, when the carried library has it; registers into 26.4's client menu registry. */
    private static void registerMenuScreens() {
        try {
            Class<?> eventClass = Class.forName("net.neoforged.neoforge.client.event.RegisterMenuScreensEvent");
            var ctor = eventClass.getConstructor(java.util.Map.class);
            java.util.Map<Object, Object> screens = new java.util.LinkedHashMap<>();
            NeoMods.post(mod -> {
                try {
                    return (net.neoforged.bus.api.Event & net.neoforged.fml.event.IModBusEvent) ctor.newInstance(screens);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
            if (screens.isEmpty()) return;
            var guiScreens = Class.forName("dev.universalcraft.shim.GuiScreens");
            java.lang.reflect.Method register = null;
            for (var m : guiScreens.getMethods()) {
                if (m.getName().equals("registerMenuScreen") && m.getParameterCount() == 2) {
                    register = m;
                    break;
                }
            }
            if (register == null) return;
            for (var e : screens.entrySet()) {
                register.invoke(null, e.getKey(), e.getValue());
            }
        } catch (ClassNotFoundException e) {
            // no mod asked for it
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** NeoForge's own event, when the carried library has it; its engine argument is only passed on to our shim. */
    private static void registerParticles() {
        try {
            var made = Class.forName("net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent").getConstructor(net.minecraft.client.particle.ParticleEngine.class);
            NeoMods.post(mod -> {
                try {
                    return (net.neoforged.bus.api.Event & net.neoforged.fml.event.IModBusEvent) made.newInstance((Object) null);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
        } catch (ClassNotFoundException e) {
            // no mod asked for it
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }
}

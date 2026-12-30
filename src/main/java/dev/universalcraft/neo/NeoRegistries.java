package dev.universalcraft.neo;

import dev.universalcraft.forge.ForgeRegistration;
import dev.universalcraft.forge.StartFailures;
import dev.universalcraft.forge.VanillaRegistry;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/** Posts the events in which converted NeoForge mods register things. */
public final class NeoRegistries {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static boolean done;

    private NeoRegistries() {
    }

    public static boolean done() {
        return done;
    }

    static void register(Collection<CustomValue.CvObject> mods) {
        Set<String> legacy = new HashSet<>();
        for (CustomValue.CvObject neo : mods) {
            if (neo.get("legacyIds").getAsBoolean()) neo.get("mods").getAsArray().forEach(m -> legacy.add(m.getAsObject().get("id").getAsString()));
        }
        registries();
        NeoStateCaches.begin();
        try {
            for (ResourceKey<?> key : order()) {
                Registry<?> registry = BuiltInRegistries.REGISTRY.getValue(key.location());
                NeoMods.post(mod -> new RegisterEvent(registry.key(), registry, legacy.contains(mod.getModId())));
            }
        } finally {
            NeoStateCaches.end();
        }
        VanillaRegistry.resolvePendingAliases();
        done = true;
        NewRegistryEvent.runBakes();
    }

    /** NeoForge's own registries, then the mods', then the ones filled from data packs. */
    private static void registries() {
        NewRegistryEvent own = new NewRegistryEvent();
        try {
            // There only when the mods brought NeoForge's classes for their game version along.
            for (Field f : Class.forName("net.neoforged.neoforge.registries.NeoForgeRegistries").getFields()) {
                if (Modifier.isStatic(f.getModifiers()) && f.get(null) instanceof Registry<?> registry) own.register(registry);
            }
        } catch (ClassNotFoundException e) {
            LOG.debug("No NeoForge registries to add", e);
        } catch (ReflectiveOperationException | LinkageError e) {
            if (!StartFailures.skipping()) throw new IllegalStateException("Could not add NeoForge's registries", e);
            StartFailures.report("neoforge", "adding NeoForge's registries", e);
        }
        vanillaFluidTypes();
        NeoMods.post(mod -> new NewRegistryEvent());
        NeoMods.post(mod -> new DataPackRegistryEvent.NewRegistry());
    }

    /**
     * NeoForge's own mod is not constructed, but mods ask for the fluid types it gives the game's fluids, and their
     * recipes name its kinds of item and fluid ingredient, so those are registered for it.
     */
    private static void vanillaFluidTypes() {
        try {
            var bus = NeoMods.containers().values().stream().map(ModContainer::getEventBus).filter(Objects::nonNull).findFirst();
            for (Field f : Class.forName("net.neoforged.neoforge.common.NeoForgeMod").getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers()) || !DeferredRegister.class.isAssignableFrom(f.getType())) continue;
                f.setAccessible(true);
                DeferredRegister<?> register = (DeferredRegister<?>) f.get(null);
                if (f.getName().equals("VANILLA_FLUID_TYPES") || register.getRegistryName().getPath().endsWith("ingredient_type")
                        || register.getRegistryName().getPath().endsWith("ingredient_types")) {
                    bus.ifPresent(register::register);
                }
            }
        } catch (ClassNotFoundException e) {
            LOG.debug("No NeoForge classes, so nothing of NeoForge's own to add", e);
        } catch (ReflectiveOperationException | LinkageError e) {
            if (!StartFailures.skipping()) throw new IllegalStateException("Could not add what NeoForge's own mod registers", e);
            StartFailures.report("neoforge", "adding what NeoForge's own mod registers", e);
        }
    }
    /** Attributes, data components and particles first, then the order in which the game fills its registries. */
    private static Set<ResourceKey<?>> order() {
        Set<ResourceKey<?>> out = new LinkedHashSet<>(List.of(Registries.ATTRIBUTE, Registries.DATA_COMPONENT_TYPE, Registries.PARTICLE_TYPE));
        // Armour materials were a registry of the game's until 1.21.2, filled before the items that hold them.
        ResourceLocation armor = ResourceLocation.withDefaultNamespace("armor_material");
        if (BuiltInRegistries.REGISTRY.containsKey(armor)) out.add(ResourceKey.createRegistryKey(armor));
        for (Registry<?> r : BuiltInRegistries.REGISTRY) out.add(r.key());
        return out;
    }

    /** @param legacy whether the mod expects items and blocks to learn their ids by being registered, as before 1.21.2 */
    public static <T> void add(Registry<T> registry, ResourceLocation id, Supplier<? extends T> value, boolean legacy) {
        ForgeRegistration.register(registry, id, value, legacy);
    }
}

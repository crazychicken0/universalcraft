// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.registries;

import dev.universalcraft.forge.ForgeRegistration;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Collects entries and registers them when their registry's turn comes. */
public class DeferredRegister<T> {
    private final ResourceKey<? extends Registry<T>> registryKey;
    private final String modid;
    private final boolean optional;
    private final Map<RegistryObject<T>, Supplier<? extends T>> entries = new LinkedHashMap<>();
    private boolean seen;
    private boolean attached;

    private DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String modid, boolean optional) {
        this.registryKey = registryKey;
        this.modid = modid;
        this.optional = optional;
    }

    public static <B> DeferredRegister<B> create(IForgeRegistry<B> registry, String modid) {
        return new DeferredRegister<>(registry.getRegistryKey(), modid, false);
    }

    public static <B> DeferredRegister<B> create(ResourceKey<? extends Registry<B>> key, String modid) {
        return new DeferredRegister<>(key, modid, false);
    }

    public static <B> DeferredRegister<B> createOptional(ResourceKey<? extends Registry<B>> key, String modid) {
        return new DeferredRegister<>(key, modid, true);
    }

    public static <B> DeferredRegister<B> create(ResourceLocation registryName, String modid) {
        return new DeferredRegister<>(ResourceKey.<B>createRegistryKey(registryName), modid, false);
    }

    public static <B> DeferredRegister<B> createOptional(ResourceLocation registryName, String modid) {
        return new DeferredRegister<>(ResourceKey.<B>createRegistryKey(registryName), modid, true);
    }

    @SuppressWarnings("unchecked")
    public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> sup) {
        if (seen) throw new IllegalStateException("Cannot register new entries to DeferredRegister after RegisterEvent has been fired.");
        RegistryObject<I> object = RegistryObject.of(ResourceKey.create((ResourceKey<? extends Registry<I>>) (Object) registryKey,
                ResourceLocation.fromNamespaceAndPath(modid, name)));
        if (entries.putIfAbsent((RegistryObject<T>) object, sup) != null) {
            throw new IllegalArgumentException("Duplicate registration " + name);
        }
        return object;
    }

    public TagKey<T> createTagKey(String path) {
        return createTagKey(ResourceLocation.fromNamespaceAndPath(modid, path));
    }

    public TagKey<T> createTagKey(ResourceLocation location) {
        return TagKey.create(registryKey, location);
    }

    public void register(IEventBus bus) {
        if (attached) throw new IllegalStateException("Cannot register DeferredRegister to more than one event bus.");
        attached = true;
        bus.addListener(EventPriority.NORMAL, false, RegisterEvent.class, this::addEntries);
        ForgeRegistration.onComplete(() -> {
            // client27: enchantments are data since 1.21 and get no RegisterEvent. The mod's objects are still made, so
            // that asking for one does not crash; no item can carry them.
            if (!seen && !entries.isEmpty() && (net.minecraft.core.registries.Registries.ENCHANTMENT.equals(registryKey)
                    || net.minecraft.core.registries.Registries.PAINTING_VARIANT.equals(registryKey)
                    // As are banner patterns.
                    || net.minecraft.core.registries.Registries.BANNER_PATTERN.equals(registryKey)
                    // Villager schedules are gone since 26.1 as well.
                    || "minecraft:schedule".equals(String.valueOf(getRegistryName())))) {
                seen = true;
                org.slf4j.LoggerFactory.getLogger("UniversalCraft").warn(
                        "Mod {}: {} is data since 1.21, so the {} entries it registers are not in the game", modid, registryKey, entries.size());
                entries.forEach((object, sup) -> object.set(sup.get()));
                return;
            }
            // Fluid types of mods are not registered yet: the objects are made, so that the fluids can use them.
            if (!seen && !entries.isEmpty() && "forge:fluid_type".equals(String.valueOf(getRegistryName()))) {
                seen = true;
                org.slf4j.LoggerFactory.getLogger("UniversalCraft").warn(
                        "Mod {}: registering its {} fluid types after the registry event", modid, entries.size());
                entries.forEach((object, sup) -> object.set(ForgeRegistration.register(
                        (Registry<T>) (Registry<?>) dev.universalcraft.forge.ForgeFluidTypes.registry(), object.getId(), sup)));
                return;
            }
            // client27: Forge's structure modifiers are not read here; go on without them.
            if (!seen && !entries.isEmpty() && "forge".equals(getRegistryName().getNamespace())
                    && getRegistryName().getPath().equals("structure_modifier_serializers")) {
                seen = true;
                org.slf4j.LoggerFactory.getLogger("UniversalCraft").warn(
                        "Mod {}: {} are not read on this version, so what they add to the world is missing", modid, getRegistryName());
                return;
            }
            if (!seen && !optional && !entries.isEmpty()) {
                throw new IllegalStateException("The registry " + getRegistryName() + " does not exist in this version, so " + modid
                        + " could not register " + entries.size() + " entries");
            }
        });
    }

    private void addEntries(RegisterEvent event) {
        if (!event.getRegistryKey().equals(registryKey)) return;
        seen = true;
        Registry<T> registry = event.getVanillaRegistry();
        entries.forEach((object, sup) -> object.set(ForgeRegistration.register(registry, object.getId(), sup)));
    }

    public Collection<RegistryObject<T>> getEntries() {
        return Collections.unmodifiableSet(entries.keySet());
    }

    public ResourceKey<? extends Registry<T>> getRegistryKey() {
        return registryKey;
    }

    public ResourceLocation getRegistryName() {
        return registryKey.location();
    }
}

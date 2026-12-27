package dev.universalcraft.shim;

import com.mojang.serialization.DynamicOps;
import java.util.Iterator;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Registries for code from before they had to be passed around, and the lookups that were renamed. */
public final class WorldRegistries {
    private static final RegistryAccess.Frozen BUILT_IN = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private WorldRegistries() {}

    /** The registries of the running game: those of the server, else those the client got from its server, else the built-in ones. */
    @SuppressWarnings("deprecation")
    public static RegistryAccess current() {
        Object game = FabricLoader.getInstance().getGameInstance();
        if (game instanceof MinecraftServer server) return server.registryAccess();
        if (game != null && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            RegistryAccess access = WorldClient.registries();
            if (access != null) return access;
        }
        return BUILT_IN;
    }

    static HolderLookup.Provider of(BlockEntity be) { return be.getLevel() != null ? be.getLevel().registryAccess() : current(); }
    static HolderLookup.Provider of(Entity e) { return e.registryAccess(); }
    static DynamicOps<Tag> ops() { return current().createSerializationContext(NbtOps.INSTANCE); }

    /** The entry of a value of a built-in registry. An unregistered one gets a direct holder, which works but cannot be saved. */
    static <T> Holder<T> holder(Registry<T> registry, T value) { return value == null ? null : registry.wrapAsHolder(value); }

    public static <T> Optional<HolderSet.Named<T>> getTag(Registry<T> r, TagKey<T> tag) { return r.get(tag); }
    public static <T> HolderSet.Named<T> getOrCreateTag(Registry<T> r, TagKey<T> tag) {
        // Before tags are bound the old method made an empty set that was filled later: the registry's own set for the
        // tag is that. (HolderSet.emptyNamed is never filled and throws when asked, so it is only for other registries.)
        try {
            Optional<HolderSet.Named<T>> bound = r.get(tag);
            if (bound.isPresent()) return bound.get();
        } catch (IllegalStateException unbound) {
            // While mods register, 26.4 has no tags to ask (tinkers23).
        }
        Optional<HolderSet.Named<T>> pending = T24PendingSets.get(tag);
        if (pending.isPresent()) return pending.get();
        if (r instanceof dev.universalcraft.forge.mixin24.T24TagRegistryAccess<?>) {
            return ((dev.universalcraft.forge.mixin24.T24TagRegistryAccess<T>) r).universalcraft$tagSet(tag);
        }
        return HolderSet.emptyNamed(r, tag);
    }
    public static <T> Stream<Holder.Reference<T>> holders(Registry<T> r) { return r.listElements(); }
    public static <T> Optional<Holder.Reference<T>> getHolderByKey(Registry<T> r, ResourceKey<T> key) { return r.get(key); }
    public static <T> Optional<Holder.Reference<T>> getHolderByName(Registry<T> r, ResourceLocation id) { return r.get(id); }
    public static <T> Optional<Holder.Reference<T>> getHolderById(Registry<T> r, int id) { return r.get(id); }
    public static <T> Holder.Reference<T> getHolderOrThrow(Registry<T> r, ResourceKey<T> key) { return r.getOrThrow(key); }
    public static <T> T getByKey(Registry<T> r, ResourceKey<T> key) { return r.getValue(key); }
    public static <T> T getByKeyOrThrow(Registry<T> r, ResourceKey<T> key) { return r.getValueOrThrow(key); }
    public static <T> Stream<TagKey<T>> getTagNames(Registry<T> r) { return r.getTags().map(HolderSet.Named::key); }
    public static <T> Stream<com.mojang.datafixers.util.Pair<TagKey<T>, HolderSet.Named<T>>> getTags(Registry<T> r) {
        return r.getTags().map(set -> com.mojang.datafixers.util.Pair.of(set.key(), set));
    }
    public static <T> HolderLookup.RegistryLookup<T> asLookup(Registry<T> r) { return r; }
    public static <T> Iterable<Holder<T>> getTagOrEmpty(Registry<T> r, TagKey<T> tag) { return r.getTagOrEmpty(tag); }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Optional<Registry> registry(RegistryAccess access, ResourceKey key) { return access.lookup(key); }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Registry registryOrThrow(RegistryAccess access, ResourceKey key) { return access.lookupOrThrow(key); }

    // 1.20.1 kept enchantments and similar in static registries.
    public static ResourceLocation parse(String id) { return ResourceLocation.parse(id); }
    public static ResourceLocation newId(String namespace, String path) { return ResourceLocation.fromNamespaceAndPath(namespace, path); }
    public static ResourceLocation split(String id, char separator) { return ResourceLocation.bySeparator(id, separator); }
    public static boolean isValid(String id) { return ResourceLocation.tryParse(id) != null; }

}
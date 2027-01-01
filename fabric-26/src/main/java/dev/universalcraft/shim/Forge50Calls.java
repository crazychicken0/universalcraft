package dev.universalcraft.shim;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;

import java.util.Optional;

/** What Forge mods of round 50 call that the game has since changed. */
public final class Forge50Calls implements net.fabricmc.api.ModInitializer {
    @Override
    public void onInitialize() {
        net.minecraftforge.server.command.EnumArgument.register();
    }

    public static java.util.Date readDate(net.minecraft.network.FriendlyByteBuf buffer) {
        return new java.util.Date(buffer.readLong());
    }

    public static net.minecraft.network.FriendlyByteBuf writeDate(net.minecraft.network.FriendlyByteBuf buffer, java.util.Date date) {
        buffer.writeLong(date.getTime());
        return buffer;
    }

    public static net.minecraft.world.phys.BlockHitResult readBlockHit(net.minecraft.network.FriendlyByteBuf buffer) {
        net.minecraft.core.BlockPos pos = buffer.readBlockPos();
        net.minecraft.core.Direction side = buffer.readEnum(net.minecraft.core.Direction.class);
        net.minecraft.world.phys.Vec3 at = new net.minecraft.world.phys.Vec3(pos.getX() + buffer.readFloat(), pos.getY() + buffer.readFloat(),
                pos.getZ() + buffer.readFloat());
        return new net.minecraft.world.phys.BlockHitResult(at, side, pos, buffer.readBoolean());
    }

    public static void writeBlockHit(net.minecraft.network.FriendlyByteBuf buffer, net.minecraft.world.phys.BlockHitResult hit) {
        net.minecraft.core.BlockPos pos = hit.getBlockPos();
        buffer.writeBlockPos(pos);
        buffer.writeEnum(hit.getDirection());
        buffer.writeFloat((float) (hit.getLocation().x - pos.getX()));
        buffer.writeFloat((float) (hit.getLocation().y - pos.getY()));
        buffer.writeFloat((float) (hit.getLocation().z - pos.getZ()));
        buffer.writeBoolean(hit.isInside());
    }

    /** No registry of this name exists, so what a mod would put in it is not registered. */
    public static net.minecraft.resources.ResourceKey<net.minecraft.core.Registry<Object>> scheduleRegistry() {
        return net.minecraft.resources.ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("schedule"));
    }

    public static <T> com.mojang.serialization.Codec<T> unit(T value) {
        return com.mojang.serialization.MapCodec.unit(value).codec();
    }

    public static <T> com.mojang.serialization.Codec<T> unitSupplied(java.util.function.Supplier<T> value) {
        return com.mojang.serialization.MapCodec.unit(value).codec();
    }

    /** Smithing trim template details are now fixed by data on the item rather than a constructor factory. */
    public static net.minecraft.world.item.SmithingTemplateItem armorTrimTemplate(
            net.minecraft.resources.ResourceKey<net.minecraft.world.item.Item> pattern, net.minecraft.world.flag.FeatureFlag[] flags) {
        return net.minecraft.world.item.SmithingTemplateItem.createArmorTrimTemplate(itemProperties());
    }

    // Block settings: a dye no longer passes as a map colour, and glowing is told by the state alone.
    /** The old test was also given the level and position; it gets an empty level here. */
    public static net.minecraft.world.level.block.state.BlockBehaviour.Properties emissiveRendering(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties properties,
            net.minecraft.world.level.block.state.BlockBehaviour.StatePredicate test) {
        return properties.emissiveRendering(state -> test.test(state, net.minecraft.world.level.EmptyBlockGetter.INSTANCE,
                net.minecraft.core.BlockPos.ZERO));
    }

    public static net.minecraft.world.level.block.state.BlockBehaviour.Properties hasPostProcess(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties properties,
            net.minecraft.world.level.block.state.BlockBehaviour.StatePredicate test) {
        return properties.postProcess((state, level, pos) -> test.test(state, level, pos) ? pos : null);
    }

    // ChestBlock takes its sounds now; these are the plain chest's, which it played before.
    public static net.minecraft.sounds.SoundEvent chestOpenSound() {
        return net.minecraft.sounds.SoundEvents.CHEST_OPEN;
    }

    public static net.minecraft.sounds.SoundEvent chestCloseSound() {
        return net.minecraft.sounds.SoundEvents.CHEST_CLOSE;
    }

    private static final java.util.Set<Object> UNFROZEN = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    /** MappedRegistry.unfreeze(), for mods that add entries after loading. */
    public static synchronized void unfreeze(net.minecraft.core.MappedRegistry<?> registry) {
        try {
            var frozen = net.minecraft.core.MappedRegistry.class.getDeclaredField("frozen");
            frozen.setAccessible(true);
            if (frozen.getBoolean(registry)) {
                frozen.setBoolean(registry, false);
                UNFROZEN.add(registry);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not reopen " + registry.key(), e);
        }
    }

    public static <T> net.minecraft.core.Registry<T> freeze(net.minecraft.core.MappedRegistry<T> registry) {
        return closeReopened(registry, registry::freeze);
    }

    /** Run vanilla's holder binding, validation and component indexing, keeping the active data pack's tag sets. */
    public static <T> net.minecraft.core.Registry<T> closeReopened(net.minecraft.core.MappedRegistry<T> registry,
            java.util.function.Supplier<net.minecraft.core.Registry<T>> freeze) {
        boolean reopened;
        synchronized (Forge50Calls.class) {
            reopened = UNFROZEN.remove(registry);
        }
        if (!reopened) return freeze.get();
        try {
            var tags = net.minecraft.core.MappedRegistry.class.getDeclaredField("allTags");
            var unbound = tags.getType().getDeclaredMethod("unbound");
            var refresh = net.minecraft.core.MappedRegistry.class.getDeclaredMethod("refreshTagsInHolders");
            tags.setAccessible(true);
            unbound.setAccessible(true);
            refresh.setAccessible(true);
            Object active = tags.get(registry);
            tags.set(registry, unbound.invoke(null));
            try {
                return freeze.get();
            } finally {
                tags.set(registry, active);
                refresh.invoke(registry);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not restore tags of " + registry.key(), e);
        }
    }

    // The placer and decorator types' constructors, which mods opened with an access transformer, take a MapCodec now.
    public static net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType<?> trunkPlacerType(com.mojang.serialization.Codec<?> codec) {
        return made(net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType.class, codec);
    }

    public static net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType<?> foliagePlacerType(com.mojang.serialization.Codec<?> codec) {
        return made(net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType.class, codec);
    }

    public static net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType<?> treeDecoratorType(com.mojang.serialization.Codec<?> codec) {
        return made(net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType.class, codec);
    }

    private static <T> T made(Class<T> type, com.mojang.serialization.Codec<?> codec) {
        try {
            var constructor = type.getDeclaredConstructor(com.mojang.serialization.MapCodec.class);
            constructor.setAccessible(true);
            return constructor.newInstance(com.mojang.serialization.MapCodec.assumeMapUnsafe(codec));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not make a " + type.getSimpleName(), e);
        }
    }
    // A fence gate's shapes, which its subclasses used; the game keeps them in private tables now.
    private static net.minecraft.world.phys.shapes.VoxelShape box(double x, double z, double x2, double top, double z2) {
        return net.minecraft.world.level.block.Block.box(x, 0, z, x2, top, z2);
    }

    public static net.minecraft.world.phys.shapes.VoxelShape gateZShape() {
        return box(0, 6, 16, 16, 10);
    }

    public static net.minecraft.world.phys.shapes.VoxelShape gateXShape() {
        return box(6, 0, 10, 16, 16);
    }

    public static net.minecraft.world.phys.shapes.VoxelShape gateZShapeLow() {
        return box(0, 6, 16, 13, 10);
    }

    public static net.minecraft.world.phys.shapes.VoxelShape gateXShapeLow() {
        return box(6, 0, 10, 13, 16);
    }

    public static net.minecraft.world.phys.shapes.VoxelShape gateZCollisionShape() {
        return box(0, 6, 16, 24, 10);
    }

    public static net.minecraft.world.phys.shapes.VoxelShape gateXCollisionShape() {
        return box(6, 0, 10, 24, 16);
    }

    public static net.minecraft.world.item.Item.Properties itemProperties() {
        return new net.minecraft.world.item.Item.Properties();
    }

    // A spawner no longer holds its weight, which is given where it is added to a list.
    private static final java.util.Map<Object, Integer> WEIGHTS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    public static net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData spawnerData(
            net.minecraft.world.entity.EntityType<?> type, int weight, int min, int max) {
        var data = new net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData(type, net.minecraft.util.valueproviders.UniformInt.of(min, max));
        WEIGHTS.put(data, weight);
        return data;
    }

    public static net.minecraft.world.level.biome.MobSpawnSettings.Builder addSpawn(net.minecraft.world.level.biome.MobSpawnSettings.Builder builder,
            net.minecraft.world.entity.MobCategory category, net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData data) {
        return builder.addSpawn(data.type(), category, WEIGHTS.getOrDefault(data, 1), data.count());
    }

    /** A banner pattern was named by a short hash alone; its picture and name come from that now. */
    public static net.minecraft.world.level.block.entity.BannerPattern bannerPattern(String hash) {
        Identifier id = Identifier.parse(hash);
        return new net.minecraft.world.level.block.entity.BannerPattern(id, "block.minecraft.banner." + id.getPath());
    }

    // RegistryCodecs.homogeneousList is holderSet now.
    public static <E> com.mojang.serialization.Codec<net.minecraft.core.HolderSet<E>> homogeneousList(
            net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<E>> registry) {
        return net.minecraft.core.registries.codec.RegistryCodecs.holderSet(registry);
    }

    public static <E> com.mojang.serialization.Codec<net.minecraft.core.HolderSet<E>> homogeneousListAlways(
            net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<E>> registry, boolean listAlways) {
        return net.minecraft.core.registries.codec.RegistryCodecs.holderSet(registry, listAlways);
    }

    public static <E> com.mojang.serialization.Codec<net.minecraft.core.HolderSet<E>> homogeneousListOf(
            net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<E>> registry, com.mojang.serialization.Codec<E> element) {
        return net.minecraft.core.registries.codec.RegistryCodecs.holderSet(registry, element);
    }

    private static java.util.Map<net.minecraft.world.level.block.Block, net.minecraft.world.level.block.Block> strippables;

    /**
     * AxeItem.STRIPPABLES. Stripping is data since 26.3, so this is read from the game's own file for axes. It was
     * immutable then too; what a data pack adds is not in it.
     */
    public static synchronized java.util.Map<net.minecraft.world.level.block.Block, net.minecraft.world.level.block.Block> strippables() {
        if (strippables != null) return strippables;
        var found = com.google.common.collect.ImmutableMap.<net.minecraft.world.level.block.Block, net.minecraft.world.level.block.Block>builder();
        try (var in = net.minecraft.world.level.block.Block.class.getResourceAsStream("/data/minecraft/block_transformer/axe.json");
                var reader = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
            for (var transform : com.google.gson.JsonParser.parseReader(reader).getAsJsonArray()) {
                var provider = transform.getAsJsonObject().getAsJsonObject("block_state_provider");
                if (provider == null || !provider.has("rules")) continue;
                for (var rule : provider.getAsJsonArray("rules")) {
                    var from = rule.getAsJsonObject().getAsJsonObject("if_true").get("blocks");
                    var then = rule.getAsJsonObject().getAsJsonObject("then").getAsJsonObject("source");
                    if (from == null || !from.isJsonPrimitive() || then == null || !then.get("id").getAsString().contains("stripped_")) continue;
                    var registry = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
                    found.put(registry.getValue(net.minecraft.resources.Identifier.parse(from.getAsString())),
                            registry.getValue(net.minecraft.resources.Identifier.parse(then.get("id").getAsString())));
                }
            }
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return strippables = found.buildKeepingLast();
    }

    /** As the old constructor: symbolic links are not followed. */
    public static net.minecraft.server.packs.repository.FolderRepositorySource folderPacks(java.nio.file.Path folder,
            net.minecraft.server.packs.PackType type, net.minecraft.server.packs.repository.PackSource source) {
        return new net.minecraft.server.packs.repository.FolderRepositorySource(folder, type, source,
                new net.minecraft.world.level.validation.DirectoryValidator(path -> false));
    }

    /** A variant of the given size in pixels. It names no picture, since none was given here. */
    public static PaintingVariant paintingVariant(int width, int height) {
        return new PaintingVariant(Math.max(1, width / 16), Math.max(1, height / 16),
                Identifier.fromNamespaceAndPath("minecraft", "kebab"), Optional.empty(), Optional.empty());
    }
}

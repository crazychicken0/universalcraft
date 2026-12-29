package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.block.state.BlockBehaviour;
import dev.universalcraft.forge.ForgeMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryFixedCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.item.Item;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.biome.MobSpawnSettings;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/** What NeoForge 1.21.1 mods call and 26.4 has in another shape (neo1211-26.rules). */
public final class NeoCalls {
    private NeoCalls() { }

    public static Codec<ItemStack> strictStackCodec() {
        return ItemStack.CODEC;
    }

    public static Codec<MobSpawnSettings.SpawnerData> spawnerCodec() {
        return MobSpawnSettings.SpawnerData.CODEC.codec();
    }

    public static Codec<net.minecraft.world.item.crafting.Ingredient> ingredientCodec() {
        return net.minecraft.world.item.crafting.Ingredient.CODEC;
    }

    /** A loot condition's, function's or entry's type is now its codec. */
    public static <T> MapCodec<T> lootType(MapCodec<T> codec) {
        return codec;
    }

    @SuppressWarnings("unchecked")
    public static Set<Block> validBlocks(BlockEntityType<?> type) {
        try {
            Field field = BlockEntityType.class.getDeclaredField("validBlocks");
            field.setAccessible(true);
            return (Set<Block>) field.get(type);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    public static <E> RegistryFixedCodec<E> fixedCodec(ResourceKey<? extends Registry<E>> registry) {
        return (RegistryFixedCodec<E>) RegistryFixedCodec.create(registry);
    }

    public static Codec<BlockBehaviour.Properties> propertiesValueCodec() {
        return MapCodec.unit(BlockBehaviour.Properties::of).codec();
    }

    public static TagKey<Item> doorItems() {
        return TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("doors"));
    }

    public static TagKey<Item> trapdoorItems() {
        return TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("trapdoors"));
    }

    /** VillagerType(name), which holds nothing now. */
    public static VillagerType villagerType(String name) {
        return new VillagerType();
    }

    /** The boat with a chest was one entity type; it is one per wood now, and oak stands for it. */
    public static EntityType<?> chestBoat() {
        return EntityTypes.OAK_CHEST_BOAT;
    }

    /** InteractionResult was an enum of six; the two it no longer has stand with their nearest. */
    public static InteractionResult[] interactionResults() {
        return new InteractionResult[] {InteractionResult.SUCCESS, InteractionResult.SUCCESS, InteractionResult.CONSUME,
                InteractionResult.CONSUME, InteractionResult.PASS, InteractionResult.FAIL};
    }

    public static int interactionOrdinal(InteractionResult result) {
        return result == InteractionResult.PASS ? 4 : result == InteractionResult.FAIL ? 5 : result == InteractionResult.CONSUME ? 2 : 0;
    }

    /** CauldronInteraction.DYED_ITEM: the game's washing of a dyed item, which it keeps to itself now. */
    public static CauldronInteraction dyedItemWash() {
        try {
            Method wash = CauldronInteractions.class.getDeclaredMethod("dyedItemIteration", BlockState.class, Level.class, BlockPos.class,
                    Player.class, InteractionHand.class, ItemStack.class);
            wash.setAccessible(true);
            return (state, level, pos, player, hand, stack) -> {
                try {
                    return (InteractionResult) wash.invoke(null, state, level, pos, player, hand, stack);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            };
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }
    public static <T extends Recipe<?>> RecipeType<T> recipeType(Identifier name) {
        return new RecipeType<T>() {
            @Override
            public String toString() {
                return name.toString();
            }
        };
    }

    public static Codec<ItemStack> singleItemCodec() {
        return ItemStack.CODEC;
    }

    /** The properties part of a block codec, which nothing reads either. */
    public static <B> RecordCodecBuilder<B, BlockBehaviour.Properties> propertiesCodec() {
        return RecordCodecBuilder.of(b -> null, MapCodec.unit(BlockBehaviour.Properties::of));
    }

    /** Blocks have no codecs any more, so nothing reads this one. */
    public static <B> MapCodec<B> simpleCodec(Function<?, B> factory) {
        return MapCodec.unit(() -> {
            throw new UnsupportedOperationException("block codecs are gone");
        });
    }

    public static long dayTime(Level level) {
        return level.getDefaultClockTime();
    }

    public static DyedItemColor dyed(int rgb, boolean showInTooltip) {
        return new DyedItemColor(rgb);
    }

    /** NeoForge's openMenu with data for the client's side of the menu. */
    public static OptionalInt openMenu(Player player, MenuProvider provider, Consumer<RegistryFriendlyByteBuf> writer) {
        if (!(player instanceof ServerPlayer server)) return OptionalInt.empty();
        AbstractContainerMenu before = server.containerMenu;
        ForgeMenus.open(server, provider, buf -> writer.accept((RegistryFriendlyByteBuf) buf));
        return server.containerMenu == before ? OptionalInt.empty() : OptionalInt.of(server.containerMenu.containerId);
    }

    public static Recipe.CommonInfo commonInfo(boolean showNotification) {
        return new Recipe.CommonInfo(showNotification);
    }

    public static Recipe.CommonInfo commonInfoShown() {
        return new Recipe.CommonInfo(true);
    }

    public static CraftingRecipe.CraftingBookInfo bookInfo(CraftingBookCategory category, String group) {
        return new CraftingRecipe.CraftingBookInfo(category, group);
    }

    public static ItemStackTemplate template(ItemStack stack) {
        return ItemStackTemplate.fromNonEmptyStack(stack);
    }

    public static HolderLookup.Provider registries() {
        return WorldRegistries.current();
    }

    /** getResultItem, which recipes no longer have: a mod's own recipe is asked, the game's give what they make. */
    public static ItemStack resultItem(Recipe<?> recipe, HolderLookup.Provider registries) {
        for (Method m : recipe.getClass().getMethods()) {
            if (m.getName().equals("getResultItem") && m.getParameterCount() == 1 && m.getReturnType() == ItemStack.class
                    && m.getParameterTypes()[0] == HolderLookup.Provider.class) {
                try {
                    return (ItemStack) m.invoke(recipe, registries);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                } catch (InvocationTargetException e) {
                    throw e.getCause() instanceof RuntimeException r ? r : new IllegalStateException(e.getCause());
                }
            }
        }
        if (recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe) return T15Recipes26.resultItem(recipe, null);
        return ItemStack.EMPTY;
    }

    public static net.minecraft.commands.arguments.UuidArgument uuidArgument() {
        return net.minecraft.commands.arguments.UuidArgument.INSTANCE;
    }

    /** ByteBufCodecs.idMapper took the id map itself; it now takes the two lookups. */
    public static <T> net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, T> idMapper(net.minecraft.core.IdMap<T> ids) {
        return net.minecraft.network.codec.ByteBufCodecs.idMapper(ids::byIdOrThrow, ids::getIdOrThrow);
    }

    /** new BlockPos(Vec3i) went. */
    public static net.minecraft.core.BlockPos blockPos(net.minecraft.core.Vec3i v) {
        return new net.minecraft.core.BlockPos(v.getX(), v.getY(), v.getZ());
    }

    public static <T> net.minecraft.resources.RegistryOps<T> registryOps(com.mojang.serialization.DynamicOps<T> ops, net.minecraft.core.HolderLookup.Provider registries) {
        return registries.createSerializationContext(ops);
    }

    public static net.minecraft.util.RandomSource threadLocalRandom() {
        return net.minecraft.util.RandomSource.createThreadLocalInstance();
    }

    public static boolean isComponentsPatchEmpty(net.minecraft.world.item.ItemStack stack) {
        return stack.getComponentsPatch().isEmpty();
    }

    /** NeoForge's Holder.getKey: the key, or null for a holder that has none. */
    public static <T> net.minecraft.resources.ResourceKey<T> holderKey(net.minecraft.core.Holder<T> holder) {
        return holder.unwrapKey().orElse(null);
    }

    /** Item sub-predicates became data component predicates. */
    public static net.minecraft.resources.ResourceKey<?> itemSubPredicateKey() {
        return net.minecraft.core.registries.Registries.DATA_COMPONENT_PREDICATE_TYPE;
    }

    public static net.minecraft.world.level.saveddata.maps.MapDecorationType mapDecorationType(net.minecraft.resources.Identifier asset,
            boolean shownOnItemFrame, int mapColor, boolean explorationMapElement, boolean trackCount) {
        return new net.minecraft.world.level.saveddata.maps.MapDecorationType(asset, shownOnItemFrame, trackCount);
    }

    public static boolean isFuel(net.minecraft.world.item.ItemStack stack) {
        return stack.has(net.minecraft.core.component.DataComponents.COOKING_FUEL);
    }

    private static net.minecraft.network.syncher.EntityDataSerializer<java.util.Optional<java.util.UUID>> optionalUuid;

    /** The serializer of entity data holding an optional UUID, which the game no longer has. */
    public static synchronized net.minecraft.network.syncher.EntityDataSerializer<java.util.Optional<java.util.UUID>> optionalUuidSerializer() {
        if (optionalUuid == null) {
            optionalUuid = net.minecraft.network.syncher.EntityDataSerializer.forValueType(
                    net.minecraft.network.codec.ByteBufCodecs.optional(net.minecraft.core.UUIDUtil.STREAM_CODEC));
            net.minecraft.network.syncher.EntityDataSerializers.registerSerializer(optionalUuid);
        }
        return optionalUuid;
    }

    public static net.minecraft.world.level.block.state.BlockState blockState(net.minecraft.world.level.block.Block block,
            it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap<net.minecraft.world.level.block.state.properties.Property<?>, Comparable<?>> values,
            com.mojang.serialization.MapCodec<net.minecraft.world.level.block.state.BlockState> codec) {
        if (values == null) values = new it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap<>();
        return new net.minecraft.world.level.block.state.BlockState(block,
                values.keySet().toArray(net.minecraft.world.level.block.state.properties.Property<?>[]::new), values.values().toArray(Comparable<?>[]::new));
    }

    public static net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest replacementTarget(net.minecraft.world.level.levelgen.feature.BlockReplacement r) {
        return r.target();
    }

    public static net.minecraft.world.level.block.state.BlockState replacementState(net.minecraft.world.level.levelgen.feature.BlockReplacement r) {
        return r.state();
    }

    public static net.minecraft.world.level.block.state.BlockBehaviour.Properties mapColor(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties properties, net.minecraft.world.item.DyeColor color) {
        return properties.mapColor(color.getMapColor());
    }
}

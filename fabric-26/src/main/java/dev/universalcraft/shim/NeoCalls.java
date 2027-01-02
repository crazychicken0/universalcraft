package dev.universalcraft.shim;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.block.state.BlockBehaviour;
import dev.universalcraft.forge.ForgeMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.RegistryFixedCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.item.Item;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.timers.TimerCallbacks;
import net.minecraft.world.level.timers.TimerQueue;
import net.minecraft.world.RandomSequences;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.OptionalInt;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/** What NeoForge 1.21.1 mods call and 26.4 has in another shape (neo1211-26.rules). */
public final class NeoCalls {
    private static final List<MemoryModuleType<?>> VILLAGER_MEMORY_TYPES = new ArrayList<>();

    private NeoCalls() { }

    public static Codec<ItemStack> strictStackCodec() {
        return ItemStack.CODEC;
    }

    public static Codec<MobSpawnSettings.SpawnerData> spawnerCodec() {
        return MobSpawnSettings.SpawnerData.CODEC.codec();
    }

    /** Old SpawnerData entries carry weight alongside type and count. Other codecs keep their data wrapper. */
    public static <T> Codec<WeightedList<T>> weightedListCodec(Codec<T> element) {
        if (element instanceof MapCodec.MapCodecCodec<T> map && map.codec() == MobSpawnSettings.SpawnerData.CODEC) {
            return WeightedList.codec(map.codec());
        }
        return WeightedList.codec(element);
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

    /** NeoForge 1.21.1 accepted a block TagKey here; 26.4's factory takes the registry's bound HolderSet. */
    public static Tool.Rule minesAndDrops(TagKey<Block> blocks, float speed) {
        return Tool.Rule.minesAndDrops(WorldRegistries.getOrCreateTag(BuiltInRegistries.BLOCK, blocks), speed);
    }

    /** 1.21.1 fake-level data supplied a callback registry; 26.4 TimerQueue owns its built-in codec instead. */
    public static <T> TimerQueue<T> timerQueue(TimerCallbacks<T> callbacks) {
        return new TimerQueue<>();
    }

    /** A 1.21.1 fake level supplied a seed; 26.4 initializes RandomSequences from saved defaults instead. */
    public static RandomSequences randomSequences(long seed) {
        return new RandomSequences();
    }

    /** ResourceKeyArgument became a serializable argument wrapper in 26.4. */
    @SuppressWarnings("unchecked")
    public static SerializableArgument.ContextfulBrigadierWrapper<ResourceKey<?>> resourceKey(ResourceKey<? extends Registry<?>> registry) {
        return (SerializableArgument.ContextfulBrigadierWrapper<ResourceKey<?>>) T23Arguments.resourceKey(registry);
    }

    /** The old summonable-entity suggestion constant became an explicit server-side suggestion provider. */
    public static com.mojang.brigadier.suggestion.SuggestionProvider<net.minecraft.commands.CommandSourceStack> summonableEntities() {
        return net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, context, builder) -> {
            BuiltInRegistries.ENTITY_TYPE.listElements().filter(type -> type.value().canSummon())
                    .forEach(type -> builder.suggest(type.key().identifier().toString()));
            return builder.buildFuture();
        });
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

    /** CauldronInteraction.BANNER: the game's banner washing interaction moved into its dispatcher bootstrap. */
    public static CauldronInteraction bannerInteraction() {
        try {
            Method wash = CauldronInteractions.class.getDeclaredMethod("bannerInteraction", BlockState.class, Level.class, BlockPos.class,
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

    /** ExtraCodecs.FLAT_COMPONENT: the flat component codec now takes its text limit as an argument. */
    public static Codec<net.minecraft.network.chat.Component> flatComponentCodec() {
        return net.minecraft.network.chat.ComponentSerialization.flatRestrictedCodec(Integer.MAX_VALUE);
    }

    /** A 1.21.1 smithing trim constructor inferred its pattern from the template item. */
    public static Holder<net.minecraft.world.item.equipment.trim.TrimPattern> trimPattern(Ingredient template) {
        var registry = NeoRecipes.registries().lookupOrThrow(net.minecraft.core.registries.Registries.TRIM_PATTERN);
        if (template != null) {
            var item = template.getSingleItem();
            if (item.isPresent()) {
                var itemId = item.orElseThrow().unwrapKey().orElseThrow().identifier();
                String path = itemId.getPath();
                String suffix = "_armor_trim_smithing_template";
                if (path.endsWith(suffix)) {
                    var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.TRIM_PATTERN,
                            net.minecraft.resources.Identifier.fromNamespaceAndPath(itemId.getNamespace(), path.substring(0, path.length() - suffix.length())));
                    var found = registry.get(key);
                    if (found.isPresent()) return found.orElseThrow();
                }
            }
        }
        var sentry = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.TRIM_PATTERN,
                net.minecraft.resources.Identifier.withDefaultNamespace("sentry"));
        return registry.get(sentry).orElseThrow(() -> new IllegalStateException("Missing built-in sentry trim pattern"));
    }

    /** DyeColor.STREAM_CODEC now has the more specific EnumStreamCodec descriptor. */
    public static net.minecraft.network.codec.StreamCodec<?, ?> dyeColorStreamCodec() {
        return net.minecraft.world.item.DyeColor.STREAM_CODEC;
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

    /** Old two-argument openMenu(MenuProvider, BlockPos); 26.4 opens with the provider alone. */
    public static OptionalInt openMenuAt(Player player, MenuProvider provider, BlockPos pos) {
        if (!(player instanceof ServerPlayer server)) return OptionalInt.empty();
        AbstractContainerMenu before = server.containerMenu;
        ForgeMenus.open(server, provider, buf -> buf.writeBlockPos(pos));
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

    /** RegistryFriendlyByteBuf.registryAccess() (renamed to registries() returning HolderGetter.Provider in 26.x). */
    public static net.minecraft.core.RegistryAccess bufRegistryAccess(RegistryFriendlyByteBuf buf) {
        if (buf != null && buf.registries() instanceof net.minecraft.core.RegistryAccess ra) return ra;
        if (WorldRegistries.current() instanceof net.minecraft.core.RegistryAccess ra) return ra;
        return net.minecraft.core.RegistryAccess.EMPTY;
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

    /** ByteBufCodecs.idMapper took the id map itself; it now takes the two lookups. */
    public static <T> net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, T> idMapper(net.minecraft.core.IdMap<T> ids) {
        return net.minecraft.network.codec.ByteBufCodecs.idMapper(ids::byIdOrThrow, ids::getIdOrThrow);
    }

    /** ByteBufCodecs.fromCodec(codec) lost its default quota. */
    public static <T> net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, T> fromCodec(com.mojang.serialization.Codec<T> codec) {
        return net.minecraft.network.codec.ByteBufCodecs.fromCodec(codec, net.minecraft.nbt.NbtAccounter::defaultQuota);
    }

    /** The builder's icon is a template now, and a tab's background makes it the root's own call. */
    public static net.minecraft.advancements.Advancement.Builder advancementDisplay(net.minecraft.advancements.Advancement.Builder builder,
            ItemStack icon, net.minecraft.network.chat.Component title, net.minecraft.network.chat.Component description,
            net.minecraft.resources.Identifier background, net.minecraft.advancements.AdvancementType type, boolean toast,
            boolean chat, boolean hidden) {
        net.minecraft.world.item.ItemStackTemplate template = net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(icon);
        return background == null ? builder.display(template, title, description, type, toast, chat, hidden)
                : builder.rootDisplay(template, title, description, background, type, toast, chat, hidden);
    }

    /** The trigger for placing a block asks where to look blocks up now. */
    public static net.minecraft.advancements.triggers.Criterion<?> placedBlock(net.minecraft.world.level.block.Block block) {
        return net.minecraft.advancements.triggers.ItemUsedOnLocationTrigger.TriggerInstance
                .placedBlock(net.minecraft.core.registries.BuiltInRegistries.BLOCK, block);
    }

    /** Tool rules take a set of blocks now. The named set is the one the game fills when tags load. */
    public static net.minecraft.world.item.component.Tool.Rule overrideSpeed(
            net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> tag, float speed) {
        Object blocks = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        try {
            var make = net.minecraft.core.MappedRegistry.class.getDeclaredMethod("getOrCreateTagForRegistration", net.minecraft.tags.TagKey.class);
            make.setAccessible(true);
            @SuppressWarnings("unchecked")
            var set = (net.minecraft.core.HolderSet<net.minecraft.world.level.block.Block>) make.invoke(blocks, tag);
            return net.minecraft.world.item.component.Tool.Rule.overrideSpeed(set, speed);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No set for the tag " + tag.location(), e);
        }
    }
    public static boolean isSlimeBlock(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(net.minecraft.world.level.block.Blocks.SLIME_BLOCK);
    }

    public static boolean isStickyBlock(net.minecraft.world.level.block.state.BlockState state) {
        return isSlimeBlock(state) || state.is(net.minecraft.world.level.block.Blocks.HONEY_BLOCK);
    }

    /** NeoForge's default answer: slime and honey do not stick to each other, anything else sticks to either. */
    public static boolean canStickTo(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.block.state.BlockState other) {
        boolean sticky = isStickyBlock(state), otherSticky = isStickyBlock(other);
        if (sticky && otherSticky) return state.is(other.getBlock());
        return sticky || otherSticky;
    }

    /** NeoForge splits setBlock in two and lets mods run the second half themselves: tell the world about the change. */
    public static void markAndNotifyBlock(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.chunk.LevelChunk chunk, net.minecraft.world.level.block.state.BlockState before,
            net.minecraft.world.level.block.state.BlockState after, int flags, int limit) {
        net.minecraft.world.level.block.state.BlockState now = level.getBlockState(pos);
        if (now != after) return;
        if (before != now) level.setBlocksDirty(pos, before, now);
        if ((flags & 2) != 0 && (!level.isClientSide() || (flags & 4) == 0)
                && (level.isClientSide() || chunk.getFullStatus().isOrAfter(net.minecraft.server.level.FullChunkStatus.BLOCK_TICKING))) {
            level.sendBlockUpdated(pos, before, after, flags);
        }
        if ((flags & 1) != 0) {
            level.updateNeighborsAt(pos, before.getBlock());
            if (!level.isClientSide() && after.hasAnalogOutputSignal()) level.updateNeighbourForOutputSignal(pos, after.getBlock());
        }
        if ((flags & 16) == 0 && limit > 0) {
            int passed = flags & ~33;
            before.updateIndirectNeighbourShapes(level, pos, passed, limit - 1);
            after.updateNeighbourShapes(level, pos, passed, limit - 1);
            after.updateIndirectNeighbourShapes(level, pos, passed, limit - 1);
        }
        level.updatePOIOnBlockStateChange(pos, before, now);
    }

    /** Only the debug world type answered yes, and the level no longer says. */
    public static boolean isDebug(net.minecraft.world.level.Level level) {
        return false;
    }

    /** Only a server level gives out map ids now. */
    public static net.minecraft.world.level.saveddata.maps.MapId freeMapId(net.minecraft.world.level.Level level) {
        if (level instanceof net.minecraft.server.level.ServerLevel server) return server.getFreeMapId();
        throw new UnsupportedOperationException("UniversalCraft: no map ids outside a server level");
    }

    /** The game no longer asks a level how bright a face is: its own factors, which are not used on an unshaded face. */
    public static float shade(net.minecraft.world.level.Level level, net.minecraft.core.Direction face, boolean shade) {
        if (!shade) return 1.0F;
        return switch (face) {
            case DOWN -> 0.5F;
            case UP -> 1.0F;
            case NORTH, SOUTH -> 0.8F;
            case WEST, EAST -> 0.6F;
        };
    }

    /** Debug screen text that levels no longer give. */
    public static String chunkSourceStats(net.minecraft.world.level.Level level) {
        return level.getChunkSource().gatherStats();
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
        // DyeColor no longer says what colour it is on a map; these are the colours it gave.
        return properties.mapColor(switch (color) {
            case WHITE -> net.minecraft.world.level.material.MapColor.SNOW;
            case ORANGE -> net.minecraft.world.level.material.MapColor.COLOR_ORANGE;
            case MAGENTA -> net.minecraft.world.level.material.MapColor.COLOR_MAGENTA;
            case LIGHT_BLUE -> net.minecraft.world.level.material.MapColor.COLOR_LIGHT_BLUE;
            case YELLOW -> net.minecraft.world.level.material.MapColor.COLOR_YELLOW;
            case LIME -> net.minecraft.world.level.material.MapColor.COLOR_LIGHT_GREEN;
            case PINK -> net.minecraft.world.level.material.MapColor.COLOR_PINK;
            case GRAY -> net.minecraft.world.level.material.MapColor.COLOR_GRAY;
            case LIGHT_GRAY -> net.minecraft.world.level.material.MapColor.COLOR_LIGHT_GRAY;
            case CYAN -> net.minecraft.world.level.material.MapColor.COLOR_CYAN;
            case PURPLE -> net.minecraft.world.level.material.MapColor.COLOR_PURPLE;
            case BLUE -> net.minecraft.world.level.material.MapColor.COLOR_BLUE;
            case BROWN -> net.minecraft.world.level.material.MapColor.COLOR_BROWN;
            case GREEN -> net.minecraft.world.level.material.MapColor.COLOR_GREEN;
            case RED -> net.minecraft.world.level.material.MapColor.COLOR_RED;
            case BLACK -> net.minecraft.world.level.material.MapColor.COLOR_BLACK;
        });
    }

    /** 1.21.1's BlockSetType had a name and a sound type; 26.4's has no name and names a sound set. */
    public static net.minecraft.world.level.block.state.properties.BlockSetType blockSetType(String name, boolean byHand, boolean byWindCharge,
            boolean byArrows, net.minecraft.world.level.block.state.properties.BlockSetType.PressurePlateSensitivity sensitivity, OldSoundType sound,
            net.minecraft.sounds.SoundEvent doorClose, net.minecraft.sounds.SoundEvent doorOpen, net.minecraft.sounds.SoundEvent trapdoorClose,
            net.minecraft.sounds.SoundEvent trapdoorOpen, net.minecraft.sounds.SoundEvent plateOff, net.minecraft.sounds.SoundEvent plateOn,
            net.minecraft.sounds.SoundEvent buttonOff, net.minecraft.sounds.SoundEvent buttonOn) {
        var set = sound.gameKey() != null ? sound.gameKey()
                : net.minecraft.world.level.block.state.properties.BlockSetType.DEFAULT_WOOD.blockSoundSet();
        return new net.minecraft.world.level.block.state.properties.BlockSetType(byHand, byWindCharge, byArrows, sensitivity, set,
                doorClose, doorOpen, trapdoorClose, trapdoorOpen, plateOff, plateOn, buttonOff, buttonOn);
    }

    /** SwordItem.createAttributes and DiggerItem.createAttributes: the tier's damage added to the item's own. */
    public static net.minecraft.world.item.component.ItemAttributeModifiers toolAttributesWhole(OldTier tier, int damage, float speed) {
        return toolAttributes(tier, (float) damage, speed);
    }

    public static net.minecraft.world.item.component.ItemAttributeModifiers toolAttributes(OldTier tier, float damage, float speed) {
        var operation = net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;
        var hand = net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND;
        return net.minecraft.world.item.component.ItemAttributeModifiers.builder()
                .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        net.minecraft.world.item.Item.BASE_ATTACK_DAMAGE_ID, damage + tier.getAttackDamageBonus(), operation), hand)
                .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED, new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        net.minecraft.world.item.Item.BASE_ATTACK_SPEED_ID, speed, operation), hand)
                .build();
    }

    /** 1.21.1's boolean FIRE_RESISTANT component is now represented by Item.Properties.fireResistant(). */
    public static DataComponentType<?> fireResistantComponent() {
        return DataComponents.DAMAGE_RESISTANT;
    }

    /** Keeps ordinary component writes intact while translating the old boolean fire-resistance component. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Item.Properties itemComponent(Item.Properties properties, DataComponentType type, Object value) {
        if (type == DataComponents.DAMAGE_RESISTANT) return Boolean.TRUE.equals(value) ? properties.fireResistant() : properties;
        return properties.component(type, value);
    }

    /** Fabric aliases cannot point at a missing registry value because the alias name becomes unregistrable. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void registryAlias(Registry registry, net.minecraft.resources.Identifier from,
            net.minecraft.resources.Identifier to) {
        dev.universalcraft.forge.VanillaRegistry.addAlias(registry, from.toString(), to.toString());
    }

    /** Legacy villager memory registrations are attached to each brain as it is created on 26.4. */
    public static ImmutableList<MemoryModuleType<?>> villagerMemoryTypes() {
        return ImmutableList.copyOf(VILLAGER_MEMORY_TYPES);
    }

    public static void setVillagerMemoryTypes(ImmutableList<MemoryModuleType<?>> types) {
        VILLAGER_MEMORY_TYPES.clear();
        VILLAGER_MEMORY_TYPES.addAll(types);
    }

    /** EntityPredicate.ADVANCEMENT_CODEC: the predicate an advancement's trigger names the player with. */
    public static com.mojang.serialization.Codec<?> advancementPredicateCodec() {
        return net.minecraft.advancements.predicates.entity.EntityPredicate.CODEC;
    }

    /** ItemStack.CODEC without the check that the item has its components yet: see UnboundStackMixin. */
    public static com.mojang.serialization.Codec<net.minecraft.world.item.ItemStack> itemStackCodec() {
        return com.mojang.serialization.Codec.lazyInitialized(() -> com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.holderByNameCodec().fieldOf("id")
                        .forGetter((net.minecraft.world.item.ItemStack s) -> s.getItem().builtInRegistryHolder()),
                net.minecraft.util.ExtraCodecs.intRange(1, 99).optionalFieldOf("count", 1)
                        .forGetter((net.minecraft.world.item.ItemStack s) -> s.getCount()),
                net.minecraft.core.component.DataComponentPatch.CODEC.optionalFieldOf("components", net.minecraft.core.component.DataComponentPatch.EMPTY)
                        .forGetter((net.minecraft.world.item.ItemStack s) -> s.getComponentsPatch()))
                .apply(i, (item, count, patch) -> new net.minecraft.world.item.ItemStack(item, count, patch))));
    }

    /** ItemPredicate.Builder.of(TagKey) and of(ItemLike...), which now take the registry to look in as well. */
    public static net.minecraft.advancements.predicates.ItemPredicate.Builder predicateOfTag(
            net.minecraft.advancements.predicates.ItemPredicate.Builder builder, net.minecraft.tags.TagKey<net.minecraft.world.item.Item> tag) {
        return builder.of(itemLookup(), tag);
    }

    public static net.minecraft.advancements.predicates.ItemPredicate.Builder predicateOfItems(
            net.minecraft.advancements.predicates.ItemPredicate.Builder builder, net.minecraft.world.level.ItemLike[] items) {
        return builder.of(itemLookup(), items);
    }

    /** The item registry for looking things up, which also names a tag before tags are loaded, as 1.21.1's did. */
    private static net.minecraft.core.HolderGetter<net.minecraft.world.item.Item> itemLookup() {
        var items = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        return new net.minecraft.core.HolderGetter<net.minecraft.world.item.Item>() {
            @Override
            public java.util.Optional<net.minecraft.core.Holder.Reference<net.minecraft.world.item.Item>> get(
                    net.minecraft.resources.ResourceKey<net.minecraft.world.item.Item> key) {
                return items.get(key);
            }

            @Override
            @SuppressWarnings("unchecked")
            public java.util.Optional<net.minecraft.core.HolderSet.Named<net.minecraft.world.item.Item>> get(
                    net.minecraft.tags.TagKey<net.minecraft.world.item.Item> tag) {
                try {
                    return ((net.minecraft.core.HolderGetter<net.minecraft.world.item.Item>) items).get(tag);
                } catch (IllegalStateException early) {
                    return ((net.minecraft.core.MappedRegistry<net.minecraft.world.item.Item>) (Object) items).createRegistrationLookup().get(tag);
                }
            }
        };
    }

    /** NeoForge's Ingredient.LIST_CODEC and LIST_CODEC_NONEMPTY. */
    public static com.mojang.serialization.Codec<java.util.List<net.minecraft.world.item.crafting.Ingredient>> ingredientList() {
        return net.minecraft.world.item.crafting.Ingredient.CODEC.listOf();
    }

    public static com.mojang.serialization.Codec<java.util.List<net.minecraft.world.item.crafting.Ingredient>> ingredientListNonEmpty() {
        return net.minecraft.world.item.crafting.Ingredient.CODEC.listOf(1, Integer.MAX_VALUE);
    }

    /** Inventory.save(ListTag): encodes non-empty slots with 1.21.1 slot numbering (0-35 main, 100-103 armor, 150 offhand). */
    public static net.minecraft.nbt.ListTag inventorySave(net.minecraft.world.entity.player.Inventory inv, net.minecraft.nbt.ListTag out) {
        HolderLookup.Provider regs = registries();
        com.mojang.serialization.DynamicOps<net.minecraft.nbt.Tag> ops = regs == null
                ? net.minecraft.nbt.NbtOps.INSTANCE
                : registryOps(net.minecraft.nbt.NbtOps.INSTANCE, regs);
        int size = inv.getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            var encoded = ItemStack.CODEC.encodeStart(ops, stack).result();
            if (encoded.isEmpty() || !(encoded.get() instanceof net.minecraft.nbt.CompoundTag tag)) continue;
            int slot = i < 36 ? i : i < 40 ? i - 36 + 100 : i == 40 ? 150 : i;
            tag.putByte("Slot", (byte) slot);
            out.add(tag);
        }
        return out;
    }

    /** Inventory.load(ListTag): clears and restores slots from 1.21.1 slot numbering. */
    public static void inventoryLoad(net.minecraft.world.entity.player.Inventory inv, net.minecraft.nbt.ListTag in) {
        inv.clearContent();
        HolderLookup.Provider regs = registries();
        com.mojang.serialization.DynamicOps<net.minecraft.nbt.Tag> ops = regs == null
                ? net.minecraft.nbt.NbtOps.INSTANCE
                : registryOps(net.minecraft.nbt.NbtOps.INSTANCE, regs);
        for (int idx = 0; idx < in.size(); idx++) {
            if (!(in.get(idx) instanceof net.minecraft.nbt.CompoundTag tag)) continue;
            if (!tag.contains("Slot")) continue;
            int raw = WorldNbt.getByte(tag, "Slot") & 255;
            int slot = raw < 36 ? raw : (raw >= 100 && raw < 104) ? raw - 100 + 36 : raw == 150 ? 40 : -1;
            if (slot < 0 || slot >= inv.getContainerSize()) continue;
            ItemStack.CODEC.parse(ops, tag).result().ifPresent(s -> { if (!s.isEmpty()) inv.setItem(slot, s); });
        }
    }

    /** ItemStack.getAttributeModifiers() from 1.21.1 (NeoForge convenience for the component). */
    public static net.minecraft.world.item.component.ItemAttributeModifiers itemAttributeModifiers(ItemStack stack) {
        return stack.getOrDefault(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
                net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
    }

    private static final java.util.Map<net.minecraft.world.entity.Entity, java.util.Collection<?>> CAPTURED_DROPS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** NeoForge's Entity.captureDrops(Collection): swaps the entity's drop-capture list and returns the old one. */
    public static java.util.Collection<?> captureDrops(net.minecraft.world.entity.Entity entity, java.util.Collection<?> drops) {
        if (drops == null) return CAPTURED_DROPS.remove(entity);
        return CAPTURED_DROPS.put(entity, drops);
    }

    /** CommonHooks.onRightClickBlock: builds, posts and always returns PlayerInteractEvent$RightClickBlock. */
    public static Object onRightClickBlock(Player player, InteractionHand hand, BlockPos pos,
            net.minecraft.world.phys.BlockHitResult hit) {
        return postNeoEvent("net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$RightClickBlock",
                player, hand, pos, hit);
    }

    /** CommonHooks.onLeftClickBlock: builds, posts and always returns PlayerInteractEvent$LeftClickBlock. */
    public static Object onLeftClickBlock(Player player, BlockPos pos, net.minecraft.core.Direction face,
            net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action action) {
        try {
            Class<?> kind = Class.forName("net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$LeftClickBlock$Action",
                    false, NeoCalls.class.getClassLoader());
            int index = action == net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK ? 0
                    : action == net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK ? 1
                    : action == net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK ? 2 : 3;
            Object[] constants = kind.getEnumConstants();
            Object mapped = constants[Math.min(index, constants.length - 1)];
            return postNeoEvent("net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$LeftClickBlock",
                    player, pos, face, mapped);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("LeftClickBlock$Action missing", e);
        }
    }

    /** CommonHooks.onInteractEntity: posts PlayerInteractEvent$EntityInteract and returns cancellation result or null. */
    public static InteractionResult onInteractEntity(Player player, net.minecraft.world.entity.Entity target, InteractionHand hand) {
        Object event = postNeoEvent("net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$EntityInteract",
                player, hand, target);
        if (event instanceof net.neoforged.bus.api.ICancellableEvent c && c.isCanceled()) {
            try {
                Object result = event.getClass().getMethod("getCancellationResult").invoke(event);
                if (result instanceof InteractionResult ir) return ir;
            } catch (ReflectiveOperationException ignored) { }
            return InteractionResult.FAIL;
        }
        return null;
    }

    /** EventHooks.onPlayerDestroyItem: posts PlayerDestroyItemEvent when carried by the NeoForge jar. */
    public static void onPlayerDestroyItem(Player player, ItemStack stack, InteractionHand hand) {
        try {
            Class<?> type = Class.forName("net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent",
                    false, NeoCalls.class.getClassLoader());
            for (var ctor : type.getConstructors()) {
                if (ctor.getParameterCount() == 3) {
                    net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post((net.neoforged.bus.api.Event) ctor.newInstance(player, stack, hand));
                    return;
                }
            }
        } catch (ClassNotFoundException ignored) {
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("PlayerDestroyItemEvent", e);
        }
    }

    /** HashMapPalette(IdMap, int, PaletteResize) -> HashMapPalette(int) in 26.x. */
    public static <T> net.minecraft.world.level.chunk.HashMapPalette<T> hashMapPalette(
            net.minecraft.core.IdMap<T> registry, int bits, net.minecraft.world.level.chunk.PaletteResize<T> resizeHandler) {
        return new net.minecraft.world.level.chunk.HashMapPalette<>(bits);
    }

    /** HashMapPalette.idFor(T) -> idFor(T, PaletteResize) in 26.x. */
    public static <T> int hashMapPaletteIdFor(net.minecraft.world.level.chunk.HashMapPalette<T> palette, T state) {
        return palette.idFor(state, net.minecraft.world.level.chunk.PaletteResize.noResizeExpected());
    }

    /** Turns 26.4's HolderGetter.Provider back into a HolderLookup.Provider for overrides from 1.21.x. */
    public static HolderLookup.Provider lookupProvider(net.minecraft.core.HolderGetter.Provider registries) {
        return registries instanceof HolderLookup.Provider p ? p : WorldRegistries.current();
    }

    /** Level.getProfilerSupplier() (removed in 1.21.2): returns Profiler::get. */
    public static java.util.function.Supplier<net.minecraft.util.profiling.ProfilerFiller> profilerSupplier(Level level) {
        return net.minecraft.util.profiling.Profiler::get;
    }

    /** LevelChunkSection(Registry<Biome>) -> LevelChunkSection(PalettedContainerFactory) in 26.x. */
    public static net.minecraft.world.level.chunk.PalettedContainerFactory palettedContainerFactory(
            net.minecraft.core.Registry<net.minecraft.world.level.biome.Biome> biomes) {
        return net.minecraft.world.level.chunk.PalettedContainerFactory.create(biomes);
    }

    /** NeoForge 1.21.1 ItemStack.getTagEnchantments() matches 26.4 ItemStack.getEnchantments(). */
    public static net.minecraft.world.item.enchantment.ItemEnchantments tagEnchantments(ItemStack stack) {
        return stack.getEnchantments();
    }

    /** NeoForge 1.21.1 ItemStack.getEnchantmentLevel(Holder<Enchantment>). */
    public static int enchantmentLevel(ItemStack stack,
            net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment) {
        return enchantment == null ? 0 : stack.getEnchantments().getLevel(enchantment);
    }

    /** NeoForge 1.21.1 ItemStack.supportsEnchantment(Holder<Enchantment>). */
    public static boolean supportsEnchantment(ItemStack stack,
            net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment) {
        return enchantment != null && enchantment.value().isSupportedItem(stack);
    }

    /** NeoForge 1.21.1 ItemStack.getTags(). */
    public static java.util.stream.Stream<TagKey<Item>> stackTags(ItemStack stack) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.wrapAsHolder(stack.getItem()).tags();
    }

    /** NeoForge 1.21.1 ItemStack.getBurnTime(RecipeType). */
    public static int burnTime(ItemStack stack, RecipeType<?> recipeType) {
        return dev.universalcraft.forge.ForgeFuel.burnTime(stack, recipeType);
    }

    /** 1.21.1 ItemContainerContents.stream(): ItemStacks including empty slots, in slot order. */
    public static java.util.stream.Stream<ItemStack> containerStream(net.minecraft.world.item.component.ItemContainerContents contents) {
        return contents.itemCopies();
    }

    /** 1.21.1 ItemContainerContents.nonEmptyStream(). */
    public static java.util.stream.Stream<ItemStack> containerNonEmptyStream(net.minecraft.world.item.component.ItemContainerContents contents) {
        return contents.nonEmptyItemCopyStream();
    }

    /** 1.21.1 ItemContainerContents.nonEmptyItems(): Iterable<ItemStack> (26.4 returns ItemStackTemplate). */
    public static Iterable<ItemStack> containerNonEmptyItems(net.minecraft.world.item.component.ItemContainerContents contents) {
        return () -> contents.nonEmptyItemCopyStream().iterator();
    }

    /** 1.21.1 ItemContainerContents.nonEmptyItemsCopy(). */
    public static java.util.List<ItemStack> containerNonEmptyItemsCopy(net.minecraft.world.item.component.ItemContainerContents contents) {
        return contents.nonEmptyItemCopyStream().toList();
    }

    /** 1.21.1 ItemContainerContents.getSlots(). */
    public static int containerSlots(net.minecraft.world.item.component.ItemContainerContents contents) {
        return contents.size();
    }

    /** 1.21.1 ItemContainerContents.getStackInSlot(int). */
    public static ItemStack containerStackInSlot(net.minecraft.world.item.component.ItemContainerContents contents, int slot) {
        if (slot < 0 || slot >= contents.size()) throw new IndexOutOfBoundsException(slot);
        return contents.itemCopies().skip(slot).findFirst().orElse(ItemStack.EMPTY);
    }

    private static Object postNeoEvent(String name, Object... args) {
        try {
            Class<?> type = Class.forName(name, false, NeoCalls.class.getClassLoader());
            for (var ctor : type.getConstructors()) {
                if (ctor.getParameterCount() != args.length) continue;
                var event = (net.neoforged.bus.api.Event) ctor.newInstance(args);
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
                return event;
            }
            throw new IllegalStateException("no constructor of " + name + " takes " + args.length);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(name, e);
        }
    }

    private static final java.lang.invoke.VarHandle CUSTOM_DATA_TAG = customDataTag();

    private static java.lang.invoke.VarHandle customDataTag() {
        try {
            return java.lang.invoke.MethodHandles.privateLookupIn(net.minecraft.world.item.component.CustomData.class,
                    java.lang.invoke.MethodHandles.lookup()).findVarHandle(net.minecraft.world.item.component.CustomData.class,
                    "tag", net.minecraft.nbt.CompoundTag.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** CustomData.getUnsafe: the tag itself, not a copy. Callers must only read it. */
    public static net.minecraft.nbt.CompoundTag customDataUnsafe(net.minecraft.world.item.component.CustomData data) {
        return (net.minecraft.nbt.CompoundTag) CUSTOM_DATA_TAG.get(data);
    }

    /** Containers.dropContentsOnDestroy, gone in 26.4: a removed container drops what it holds. */
    public static void dropContentsOnDestroy(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.block.state.BlockState newState, net.minecraft.world.level.Level level,
            net.minecraft.core.BlockPos pos) {
        if (state.is(newState.getBlock())) return;
        if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container container) {
            net.minecraft.world.Containers.dropContents(level, pos, container);
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
    }

    /** NeoForge's enchanting power of a block; 26.4 knows it by a block tag. */
    public static float enchantPowerBonus(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.LevelReader level, net.minecraft.core.BlockPos pos) {
        return state.is(net.minecraft.tags.BlockTags.ENCHANTMENT_POWER_PROVIDER) ? 1 : 0;
    }

    /** DimensionType.natural, gone in 26.4: an overworld-like dimension, open to the sky. */
    public static boolean natural(net.minecraft.world.level.dimension.DimensionType type) {
        return type.hasSkyLight() && !type.hasCeiling();
    }

    /** SignBlockEntity.createCommandSourceStack, gone in 26.4: who a sign's text is resolved as. */
    public static net.minecraft.commands.CommandSourceStack signCommandSource(net.minecraft.world.entity.player.Player player,
            net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return null;
        var source = server.getServer().createCommandSourceStack().withSource(net.minecraft.commands.CommandSource.NULL)
                .withLevel(server).withPosition(net.minecraft.world.phys.Vec3.atCenterOf(pos));
        return player == null ? source : source.withEntity(player);
    }

    /** ComponentUtils.updateForEntity, which 26.4 calls resolve with a context. */
    public static net.minecraft.network.chat.MutableComponent updateForEntity(net.minecraft.commands.CommandSourceStack source,
            net.minecraft.network.chat.Component text, net.minecraft.world.entity.Entity entity, int depth)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (source == null) return text.copy();
        var context = net.minecraft.network.chat.ResolutionContext.builder().withSource(source);
        if (entity != null) context.withEntityOverride(entity);
        return net.minecraft.network.chat.ComponentUtils.resolve(context.build(), text, depth);
    }

    /** NeoForge's Level.isAreaLoaded: whether every chunk within that many blocks is there. */
    public static boolean isAreaLoaded(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, int range) {
        return level.hasChunksAt(pos.offset(-range, -range, -range), pos.offset(range, range, range));
    }

    /** NeoForge's BlockState.rotate with a level and position, which most blocks answer as the plain rotation. */
    public static net.minecraft.world.level.block.state.BlockState rotate(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.Rotation rotation) {
        return state.rotate(rotation);
    }

    /** BlockState.getValues was a map of property to value before it became a stream of pairs. */
    public static java.util.Map<net.minecraft.world.level.block.state.properties.Property<?>, Comparable<?>> getValues(
            net.minecraft.world.level.block.state.BlockState state) {
        java.util.Map<net.minecraft.world.level.block.state.properties.Property<?>, Comparable<?>> values = new java.util.LinkedHashMap<>();
        state.getValues().forEach(value -> values.put(value.property(), value.value()));
        return values;
    }

    public static int getTagEnchantmentLevel(net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment,
            net.minecraft.world.item.ItemStack stack) {
        return net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack);
    }

    /** Attribute modifiers are shown unless the tooltip display component says otherwise, which they no longer know. */
    public static boolean showInTooltip(net.minecraft.world.item.component.ItemAttributeModifiers modifiers) {
        return true;
    }

    /** NeoForge's rail shape query, which most rails answer with their shape property. */
    public static net.minecraft.world.level.block.state.properties.RailShape getRailDirection(
            net.minecraft.world.level.block.BaseRailBlock rail, net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
            net.minecraft.world.entity.vehicle.minecart.AbstractMinecart cart) {
        return state.getValue(rail.getShapeProperty());
    }

    public static String getString(net.minecraft.network.chat.FormattedText text) {
        StringBuilder out = new StringBuilder();
        text.visitWithoutResult(part -> {
            out.append(part);
            return java.util.Optional.empty();
        });
        return out.toString();
    }

    /** NeoForge's extra block light per chunk: not stored yet, so a block that sets it stays unlit. */
    public static net.neoforged.neoforge.common.world.AuxiliaryLightManager getAuxLightManager(
            net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return new net.neoforged.neoforge.common.world.AuxiliaryLightManager() {
            @Override
            public void setLightAt(net.minecraft.core.BlockPos at, int light) {
            }

            @Override
            public int getLightAt(net.minecraft.core.BlockPos at) {
                return 0;
            }
        };
    }

    public static net.neoforged.neoforge.common.world.AuxiliaryLightManager getAuxLightManagerOfGetter(
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return getAuxLightManager((net.minecraft.world.level.Level) null, pos);
    }

    public static boolean isAreaLoadedReader(net.minecraft.world.level.LevelReader level, net.minecraft.core.BlockPos pos, int range) {
        return level.hasChunksAt(pos.offset(-range, -range, -range), pos.offset(range, range, range));
    }

    /** PacketFlow.isClientbound() */
    public static boolean isClientbound(net.minecraft.network.protocol.PacketFlow flow) {
        return flow == net.minecraft.network.protocol.PacketFlow.CLIENTBOUND;
    }

    /** PacketFlow.isServerbound() */
    public static boolean isServerbound(net.minecraft.network.protocol.PacketFlow flow) {
        return flow == net.minecraft.network.protocol.PacketFlow.SERVERBOUND;
    }

    /** GsonHelper.fromJson(gson, reader, type, lenient) */
    public static Object fromJson(com.google.gson.Gson gson, java.io.Reader reader, Class<?> type, boolean lenient) {
        try {
            com.google.gson.stream.JsonReader json = new com.google.gson.stream.JsonReader(reader);
            json.setStrictness(lenient ? com.google.gson.Strictness.LENIENT : com.google.gson.Strictness.STRICT);
            Object value = gson.getAdapter(type).read(json);
            if (value == null) throw new com.google.gson.JsonParseException("JSON data was null or empty");
            return value;
        } catch (java.io.IOException e) {
            throw new com.google.gson.JsonParseException(e);
        }
    }

    /** ReloadableServerResources.getRegistryLookup() */
    public static net.minecraft.core.HolderLookup.Provider getRegistryLookup(net.minecraft.server.ReloadableServerResources resources) {
        return (net.minecraft.core.HolderLookup.Provider) dev.universalcraft.neo.NeoDataEvents.registries(resources);
    }

    /** ReloadableServerResources.getConditionContext(): NeoForge's empty context, which knows no tags. */
    public static Object getConditionContext(net.minecraft.server.ReloadableServerResources resources) {
        try {
            return Class.forName("net.neoforged.neoforge.common.conditions.ICondition$IContext", true, NeoCalls.class.getClassLoader())
                    .getField("EMPTY").get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Moonlight's ForgeHelper.conditionalOps, which reaches NeoForge's ContextAwareReloadListener through an accessor
     * mixin that has no target here. Without NeoForge's context the plain registry ops read the same files.
     */
    public static <T> net.minecraft.resources.RegistryOps<T> conditionalOps(com.mojang.serialization.DynamicOps<T> ops,
            net.minecraft.core.HolderLookup.Provider registries,
            net.minecraft.server.packs.resources.SimplePreparableReloadListener<?> listener) {
        return registries.createSerializationContext(ops);
    }

    /** ParticleArgument.readParticle(reader, registries): read now by the command argument itself. */
    public static net.minecraft.core.particles.ParticleOptions readParticle(com.mojang.brigadier.StringReader reader,
            net.minecraft.core.HolderLookup.Provider registries) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        // The game's own two private steps: the type's id, then its options as NBT.
        try {
            java.lang.reflect.Method readType = null, read = null;
            for (var method : net.minecraft.commands.arguments.ParticleArgument.class.getDeclaredMethods()) {
                if (method.getName().equals("readParticleType")) readType = method;
                if (method.getName().equals("readParticle") && method.getParameterCount() == 4) read = method;
            }
            readType.setAccessible(true);
            read.setAccessible(true);
            Object type = readType.invoke(null, reader, registries.lookupOrThrow(net.minecraft.core.registries.Registries.PARTICLE_TYPE));
            var parser = net.minecraft.nbt.TagParser.create(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE));
            return (net.minecraft.core.particles.ParticleOptions) read.invoke(null, parser, reader, type, registries);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof com.mojang.brigadier.exceptions.CommandSyntaxException syntax) throw syntax;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** NeoForge's Recipe.CONDITIONAL_CODEC: a recipe with the conditions under which it loads. */
    public static com.mojang.serialization.Codec<?> conditionalRecipeCodec() {
        try {
            return (com.mojang.serialization.Codec<?>) Class.forName("net.neoforged.neoforge.common.conditions.ConditionalOps",
                    false, NeoCalls.class.getClassLoader()).getMethod("createConditionalCodecWithConditions", com.mojang.serialization.Codec.class)
                    .invoke(null, net.minecraft.world.item.crafting.Recipe.DIRECT_CODEC);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("ConditionalOps", e);
        }
    }

    /** Recipe.CODEC as it was: the recipe itself, where the game's now reads a holder. */
    public static com.mojang.serialization.Codec<?> recipeCodec() {
        return net.minecraft.world.item.crafting.Recipe.DIRECT_CODEC;
    }

    /** WorldData.worldGenOptions(): 26.4 keeps them with the server's world generation settings. */
    public static net.minecraft.world.level.levelgen.WorldOptions worldGenOptions(net.minecraft.world.level.storage.WorldData data) {
        return net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer().getWorldGenSettings().options();
    }

    public static void debugNeighbors(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) { }

    public static net.minecraft.world.level.levelgen.structure.StructureStart structureStart(net.minecraft.world.level.StructureManager structures,
            net.minecraft.core.SectionPos section, net.minecraft.world.level.levelgen.structure.Structure structure,
            net.minecraft.world.level.chunk.StructureAccess access) {
        return structures.getStartForStructure(structure, access);
    }

    public static boolean structureValid(net.minecraft.world.level.levelgen.structure.StructureStart start) {
        return !start.getPieces().isEmpty();
    }
}

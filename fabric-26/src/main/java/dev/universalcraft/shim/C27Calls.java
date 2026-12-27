package dev.universalcraft.shim;

import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolAction;

import java.lang.reflect.Method;
import java.util.Optional;

/** 26.4: smaller calls of 1.20.1 code that mods' blocks and items make in play, each answered with today's game. */
public final class C27Calls {
    private C27Calls() {
    }

    public static Vec3 center(BlockPos pos) {
        return Vec3.atCenterOf(pos);
    }

    /** The furnace-like blocks' cached recipe look-up, which now takes a recipe input and answers a holder. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Optional cachedRecipe(RecipeManager.CachedCheck check, Container container, Level level) {
        if (!(level instanceof ServerLevel server)) return Optional.empty();
        RecipeInput input = container instanceof RecipeInput in ? in : new SingleRecipeInput(container.getItem(0));
        Optional<RecipeHolder<?>> found = check.getRecipeFor(input, server);
        return found.map(RecipeHolder::value);
    }

    /** Forge's ItemStack.canPerformAction: the item's own answer if it gives one, else what a tool of its kind can do. */
    public static boolean canPerformAction(ItemStack stack, ToolAction action) {
        Item item = stack.getItem();
        if (ForgeItemHooks.overrides(item, "canPerformAction", ItemStack.class, ToolAction.class)) {
            try {
                Method own = item.getClass().getMethod("canPerformAction", ItemStack.class, ToolAction.class);
                own.setAccessible(true);
                return (Boolean) own.invoke(item, stack, action);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        String name = action.name();
        if (name.startsWith("axe_")) return stack.is(ItemTags.AXES);
        if (name.equals("pickaxe_dig")) return stack.is(ItemTags.PICKAXES);
        if (name.startsWith("shovel_")) return stack.is(ItemTags.SHOVELS);
        if (name.equals("hoe_dig") || name.equals("till")) return stack.is(ItemTags.HOES);
        if (name.startsWith("sword_")) return stack.is(ItemTags.SWORDS);
        if (name.startsWith("shears_")) return item instanceof ShearsItem;
        if (name.equals("fishing_rod_cast")) return item instanceof net.minecraft.world.item.FishingRodItem;
        if (name.equals("shield_block")) return item instanceof ShieldItem;
        return false;
    }

    public static boolean hasFrostWalker(LivingEntity entity) {
        return entity.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.FROST_WALKER)
                .map(h -> EnchantmentHelper.getEnchantmentLevel(h, entity) > 0).orElse(false);
    }

    public static OldSoundType soundType(BlockState state) {
        return OldSoundType.of(state);
    }

    /** The BlockBehaviour.soundType field, read on a block. */
    public static OldSoundType soundTypeOf(net.minecraft.world.level.block.state.BlockBehaviour block) {
        return soundType(((Block) block).defaultBlockState());
    }

    public static ItemParticleOption itemParticle(ParticleType<ItemParticleOption> type, ItemStack stack) {
        return new ItemParticleOption(type, ItemStackTemplate.fromNonEmptyStack(stack));
    }

    public static void incrementOpeners(ContainerOpenersCounter counter, Player player, Level level, BlockPos pos, BlockState state) {
        counter.incrementOpeners(player, level, pos, state, player.blockInteractionRange());
    }

    public static void decrementOpeners(ContainerOpenersCounter counter, Player player, Level level, BlockPos pos, BlockState state) {
        counter.decrementOpeners(player, level, pos, state);
    }

    public static void setCustomName(BaseContainerBlockEntity entity, Component name) {
        entity.name = name;
    }

    public static boolean tryLoadLootTable(RandomizableContainerBlockEntity entity, CompoundTag tag) {
        Optional<String> table = tag.getString("LootTable");
        if (table.isEmpty()) return false;
        entity.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(table.get())));
        entity.setLootTableSeed(tag.getLongOr("LootTableSeed", 0L));
        return true;
    }

    public static boolean trySaveLootTable(RandomizableContainerBlockEntity entity, CompoundTag tag) {
        if (entity.getLootTable() == null) return false;
        tag.putString("LootTable", entity.getLootTable().identifier().toString());
        if (entity.getLootTableSeed() != 0L) tag.putLong("LootTableSeed", entity.getLootTableSeed());
        return true;
    }

    public static TemptGoal temptGoal(PathfinderMob mob, double speed, Ingredient food, boolean canScare) {
        return new TemptGoal(mob, speed, food, canScare);
    }

    public static void angerNearbyPiglins(Player player, boolean onlyIfSeen) {
        if (player.level() instanceof ServerLevel level) PiglinAi.angerNearbyPiglins(level, player, onlyIfSeen);
    }

    public static boolean isHurt(Player player) {
        return player.getHealth() > 0.0F && player.getHealth() < player.getMaxHealth();
    }

    public static void eat(FoodData data, Item item, ItemStack stack) {
        net.minecraft.world.food.FoodProperties food = stack.get(DataComponents.FOOD);
        if (food == null) food = new ItemStack(item).get(DataComponents.FOOD);
        if (food != null) data.eat(food);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static InteractionResultHolder startUsingInstantly(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder(ItemUtils.startUsingInstantly(level, player, hand), player.getItemInHand(hand));
    }

    /** A mod's soil block answers for itself (these were Forge methods of Block); else Forge's defaults. */
    private static Boolean own(BlockState state, String name, Class<?>[] types, Object... arguments) {
        Block block = state.getBlock();
        if (!ForgeItemHooks.overrides(block, name, types)) return null;
        try {
            Method m = block.getClass().getMethod(name, types);
            m.setAccessible(true);
            return (Boolean) m.invoke(block, arguments);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        Boolean own = own(state, "isFertile", new Class<?>[] {BlockState.class, BlockGetter.class, BlockPos.class}, state, level, pos);
        if (own != null) return own;
        return state.is(Blocks.FARMLAND) && state.getValue(FarmlandBlock.MOISTURE) > 0;
    }

    public static boolean canBeHydrated(BlockState state, BlockGetter level, BlockPos pos, FluidState fluid, BlockPos fluidPos) {
        Boolean own = own(state, "canBeHydrated", new Class<?>[] {BlockState.class, BlockGetter.class, BlockPos.class, FluidState.class, BlockPos.class},
                state, level, pos, fluid, fluidPos);
        if (own != null) return own;
        return fluid.is(FluidTags.WATER);
    }

    public static TagKey<Block> mushroomGrowBlock() {
        return BlockTags.OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT;
    }
}
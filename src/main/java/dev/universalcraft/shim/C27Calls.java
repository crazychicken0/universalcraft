package dev.universalcraft.shim;

import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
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
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Smaller calls of 1.20.1 code that mods' blocks and items make in play, each answered with today's game (rules in
 * delight45.rules). The 26.4 copy has these and more, with the same signatures.
 */
public final class C27Calls {
    private C27Calls() {
    }

    /** The furnace-like blocks' cached recipe look-up, which now takes a recipe input and answers a holder. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Optional cachedRecipe(RecipeManager.CachedCheck check, Container container, Level level) {
        if (!(level instanceof ServerLevel server)) return Optional.empty();
        RecipeInput input = container instanceof RecipeInput in ? in : new SingleRecipeInput(container.getItem(0));
        Optional<RecipeHolder<?>> found = check.getRecipeFor(input, server);
        return found.map(RecipeHolder::value);
    }

    public static boolean hasFrostWalker(LivingEntity entity) {
        return entity.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.FROST_WALKER)
                .map(h -> EnchantmentHelper.getEnchantmentLevel(h, entity) > 0).orElse(false);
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
        entity.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(table.get())));
        entity.setLootTableSeed(tag.getLongOr("LootTableSeed", 0L));
        return true;
    }

    public static boolean trySaveLootTable(RandomizableContainerBlockEntity entity, CompoundTag tag) {
        if (entity.getLootTable() == null) return false;
        tag.putString("LootTable", entity.getLootTable().location().toString());
        if (entity.getLootTableSeed() != 0L) tag.putLong("LootTableSeed", entity.getLootTableSeed());
        return true;
    }

    public static TemptGoal temptGoal(PathfinderMob mob, double speed, Ingredient food, boolean canScare) {
        return new TemptGoal(mob, speed, food, canScare);
    }

    public static void angerNearbyPiglins(Player player, boolean onlyIfSeen) {
        if (player.level() instanceof ServerLevel level) PiglinAi.angerNearbyPiglins(level, player, onlyIfSeen);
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

    /** A mod's soil block answers for itself (this was a Forge method of Block); else Forge's default. */
    public static boolean canBeHydrated(BlockState state, BlockGetter level, BlockPos pos, FluidState fluid, BlockPos fluidPos) {
        Block block = state.getBlock();
        Class<?>[] types = {BlockState.class, BlockGetter.class, BlockPos.class, FluidState.class, BlockPos.class};
        if (!ForgeItemHooks.overrides(block, "canBeHydrated", types)) return fluid.is(FluidTags.WATER);
        try {
            Method m = block.getClass().getMethod("canBeHydrated", types);
            m.setAccessible(true);
            return (Boolean) m.invoke(block, state, level, pos, fluid, fluidPos);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
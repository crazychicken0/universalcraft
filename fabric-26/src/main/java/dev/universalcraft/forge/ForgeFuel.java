package dev.universalcraft.forge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Forge's ForgeHooks.getBurnTime on 26.4: an item that overrides Forge's Item.getBurnTime(stack, recipeType) answers
 * first (-1 meaning "ask the game"), then the stack's cooking fuel component, worked out in an empty loot context on
 * the overworld (a furnace gives its own block; Forge's hook has none). Without a server (a client on a remote
 * server) only the item's own answer is known.
 */
public final class ForgeFuel {
    private ForgeFuel() { }

    /** Forge's Item.getBurnTime, added to Item by T7FuelItemMixin with Forge's default -1. */
    public interface Burnable {
        int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType);
    }

    public static int burnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
        if (stack.isEmpty()) return 0;
        int own = own(stack, recipeType);
        if (own == -1) own = vanilla(stack);
        return net.minecraftforge.event.ForgeEventFactory.getItemBurnTime(stack, own, recipeType); // FurnaceFuelBurnTimeEvent (tinkers8)
    }

    /**
     * The same, given the game's own burn time of the stack, as a furnace works it out with its own block (tinkers8's
     * T8FurnaceMixin calls this where Forge's furnaces called ForgeHooks.getBurnTime).
     */
    public static int burnTime(ItemStack stack, @Nullable RecipeType<?> recipeType, int vanilla) {
        if (stack.isEmpty()) return 0;
        int own = own(stack, recipeType);
        return net.minecraftforge.event.ForgeEventFactory.getItemBurnTime(stack, own == -1 ? vanilla : own, recipeType);
    }

    /** The item's own Forge burn time, or -1 when it has none (it does not override getBurnTime, or answers -1). */
    private static int own(ItemStack stack, @Nullable RecipeType<?> recipeType) {
        if (!ForgeItemHooks.overrides(stack.getItem(), "getBurnTime", ItemStack.class, RecipeType.class)) return -1;
        return ((Burnable) stack.getItem()).getBurnTime(stack, recipeType);
    }

    private static int vanilla(ItemStack stack) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !stack.has(DataComponents.COOKING_FUEL)) return 0;
        LootContext context = new LootContext.Builder(new LootParams.Builder(server.overworld()).create(LootContextParamSets.EMPTY)).create(Optional.empty());
        return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
    }

    /** The main copy's client lookup; 26.4 has no client fuel values to ask. */
    static final class Local {
        private Local() { }
    }
}

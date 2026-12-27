package dev.universalcraft.forge;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.FuelValues;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

/**
 * Forge's ForgeHooks.getBurnTime: an item that overrides Forge's Item.getBurnTime(stack, recipeType) answers first
 * (-1 meaning "ask the game"), then the game's fuel values: the server's, or on a client without one, the client
 * level's. fabric-26 has its own copy (fuel is an item component there).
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
        if (own == -1) {
            FuelValues fuel = fuelValues();
            own = fuel == null ? 0 : fuel.burnDuration(stack);
        }
        return net.minecraftforge.event.ForgeEventFactory.getItemBurnTime(stack, own, recipeType); // FurnaceFuelBurnTimeEvent (tinkers8)
    }

    /**
     * The same, given the game's own burn time of the stack, as the game's furnaces work it out (tinkers8's
     * T8FurnaceMixin and T8FurnaceMenuMixin call this where Forge's furnaces called ForgeHooks.getBurnTime).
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

    @Nullable
    private static FuelValues fuelValues() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) return server.fuelValues();
        if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) return Local.fuelValues();
        return null;
    }

    /** Only loaded on the client. */
    static final class Local {
        @Nullable
        static FuelValues fuelValues() {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            return level == null ? null : level.fuelValues();
        }
    }
}
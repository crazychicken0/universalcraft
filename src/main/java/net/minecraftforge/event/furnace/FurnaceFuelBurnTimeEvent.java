package net.minecraftforge.event.furnace;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Forge's event deciding how long a stack burns as fuel, posted by ForgeHooks.getBurnTime: for the game's furnaces,
 * blast furnaces and smokers (T8FurnaceMixin, T8FurnaceMenuMixin) and for mods asking. Setting a burn time of 0 or more
 * cancels the event (as in Forge); 0 means the stack is no fuel.
 */
@Cancelable
public class FurnaceFuelBurnTimeEvent extends Event {
    private final ItemStack itemStack;
    @Nullable private final RecipeType<?> recipeType;
    private int burnTime;

    public FurnaceFuelBurnTimeEvent(ItemStack itemStack, int burnTime, @Nullable RecipeType<?> recipeType) {
        this.itemStack = itemStack;
        this.burnTime = burnTime;
        this.recipeType = recipeType;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    @Nullable
    public RecipeType<?> getRecipeType() {
        return recipeType;
    }

    public void setBurnTime(int burnTime) {
        if (burnTime >= 0) {
            this.burnTime = burnTime;
            setCanceled(true);
        }
    }

    public int getBurnTime() {
        return burnTime;
    }
}
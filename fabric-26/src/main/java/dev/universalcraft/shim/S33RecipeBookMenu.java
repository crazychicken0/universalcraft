package dev.universalcraft.shim;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * RecipeBookMenu of before 1.21.2 ("extend" rule in screens33-26.rules). The mod's menu says which of its slots are the
 * ingredient grid with the methods below, which 1.20.1 declared on the class and mods override; a recipe picked in the
 * book is put there as 1.20.1's ServerPlaceRecipe did it: what lies in the grid goes back to the inventory, then the
 * ingredients are taken from it, one craft per click, as many as possible with shift.
 */
public abstract class S33RecipeBookMenu extends RecipeBookMenu {
    /** When this menu's book was last asked for its list, and what was sent (RecipeBooks). */
    public long universalcraft$askedAt;
    public byte[] universalcraft$listSent;

    public S33RecipeBookMenu(MenuType<?> type, int id) {
        super(type, id);
    }

    // ---- as 1.20.1 had them; the mod's menu overrides them

    public boolean recipeMatches(Recipe<?> recipe) {
        return false;
    }

    public int getResultSlotIndex() {
        return -1;
    }

    public int getGridWidth() {
        return 0;
    }

    public int getGridHeight() {
        return 0;
    }

    public int getSize() {
        return 0;
    }

    public boolean shouldMoveToInventory(int slot) {
        return slot != getResultSlotIndex();
    }

    /** The slots a recipe's ingredients go into, in order: the first grid width times height, without the result. */
    public List<Slot> universalcraft$grid() {
        List<Slot> grid = new ArrayList<>();
        int cells = getGridWidth() * getGridHeight();
        for (int i = 0; grid.size() < cells && i < slots.size(); i++) {
            if (i != getResultSlotIndex()) grid.add(slots.get(i));
        }
        return grid;
    }

    @Override
    public PostPlaceAction handlePlacement(boolean all, boolean creative, RecipeHolder<?> holder, ServerLevel level, Inventory inventory) {
        Recipe<?> recipe = holder.value();
        PlacementInfo placement = recipe.placementInfo();
        List<Slot> grid = universalcraft$grid();
        if (placement.isImpossibleToPlace() || placement.ingredients().size() > grid.size()) return PostPlaceAction.NOTHING;

        // How many crafts already lie there, when what lies there is this recipe.
        int lying = 0;
        if (matchesGrid(recipe)) {
            lying = Integer.MAX_VALUE;
            for (Slot slot : grid) if (slot.hasItem()) lying = Math.min(lying, slot.getItem().getCount());
            if (lying == Integer.MAX_VALUE) lying = 0;
        }

        StackedItemContents have = new StackedItemContents();
        inventory.fillStackedContents(have);
        for (int i = 0; i < getSize() && i < slots.size(); i++) {
            if (shouldMoveToInventory(i)) have.accountSimpleStack(slots.get(i).getItem());
        }
        int most = have.getBiggestCraftableStack(recipe, item -> { });
        int amount = all ? most : Math.min(lying + 1, most);

        List<Holder<Item>> chosen = new ArrayList<>();
        while (amount > 0) {
            chosen.clear();
            if (!have.canCraft(recipe, amount, chosen::add)) return PostPlaceAction.NOTHING;
            int fits = amount;
            for (Holder<Item> item : chosen) fits = Math.min(fits, new ItemStack(item).getMaxStackSize());
            if (fits == amount) break;
            amount = fits;
        }

        // Every slot to be filled must be empty by then, or what lies there would be overwritten; and it must take the
        // item. A menu where one cannot is left as it is.
        for (int i = 0; i < chosen.size() && amount > 0; i++) {
            Slot slot = grid.get(i);
            if (slot.hasItem() && !emptied(slot)) return PostPlaceAction.NOTHING;
            if (!slot.mayPlace(source(chosen.get(i), inventory))) return PostPlaceAction.NOTHING;
        }

        // Empty the grid first. A stack the inventory has no room for stays where it is, and nothing else is moved.
        for (int i = 0; i < getSize() && i < slots.size(); i++) {
            Slot slot = slots.get(i);
            if (!shouldMoveToInventory(i) || !slot.hasItem()) continue;
            ItemStack rest = slot.getItem().copy();
            // In creative, add() discards what does not fit.
            if (creative && inventory.getFreeSlot() < 0) return PostPlaceAction.NOTHING;
            inventory.add(rest);
            slot.set(rest);
            if (!rest.isEmpty()) return PostPlaceAction.NOTHING;
        }
        if (amount <= 0) return PostPlaceAction.PLACE_GHOST_RECIPE;

        // A slot may hold less than the item's stack; every slot gets the same number of crafts.
        for (int i = 0; i < chosen.size(); i++) {
            amount = Math.min(amount, grid.get(i).getMaxStackSize(source(chosen.get(i), inventory)));
        }
        if (amount <= 0) return PostPlaceAction.NOTHING;

        for (int i = 0; i < chosen.size(); i++) {
            ItemStack placed = ItemStack.EMPTY;
            for (ItemStack stack : inventory.getNonEquipmentItems()) {
                if (stack.isEmpty() || !stack.is(chosen.get(i)) || !Inventory.isUsableForCrafting(stack)) continue;
                if (!placed.isEmpty() && !ItemStack.isSameItemSameComponents(placed, stack)) continue;
                ItemStack taken = stack.split(amount - placed.getCount());
                if (placed.isEmpty()) placed = taken;
                else placed.grow(taken.getCount());
                if (placed.getCount() >= amount) break;
            }
            grid.get(i).set(placed);
        }
        inventory.setChanged();
        return PostPlaceAction.NOTHING;
    }

    /** Whether placing a recipe moves this slot's stack back to the inventory. */
    private boolean emptied(Slot slot) {
        int i = slots.indexOf(slot);
        return i < getSize() && shouldMoveToInventory(i);
    }

    /** The stack of that item which would be laid into a slot: one from the inventory, or one lying in the grid. */
    private ItemStack source(Holder<Item> item, Inventory inventory) {
        for (ItemStack stack : inventory.getNonEquipmentItems()) {
            if (stack.is(item) && Inventory.isUsableForCrafting(stack)) return stack;
        }
        for (Slot slot : universalcraft$grid()) if (slot.getItem().is(item)) return slot.getItem();
        return new ItemStack(item);
    }

    private boolean matchesGrid(Recipe<?> recipe) {
        try {
            return recipeMatches(recipe);
        } catch (ClassCastException another) {
            return false; // the menu's method takes its own kind of recipe only
        }
    }
}

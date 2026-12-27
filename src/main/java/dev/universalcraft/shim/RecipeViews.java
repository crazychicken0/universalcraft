package dev.universalcraft.shim;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;

/** Adapters between the old Container-based recipe calls and RecipeInput. */
public final class RecipeViews {
    private RecipeViews() {}

    /** Read-only live view of a RecipeInput as a Container. */
    public static class InputView implements Container {
        private final RecipeInput input;

        public InputView(RecipeInput input) {
            this.input = input;
        }

        public RecipeInput input() {
            return input;
        }

        @Override
        public int getContainerSize() {
            return input.size();
        }

        @Override
        public boolean isEmpty() {
            int size = input.size();
            for (int i = 0; i < size; i++) {
                if (!input.getItem(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            if (slot < 0 || slot >= input.size()) {
                return ItemStack.EMPTY;
            }
            return input.getItem(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            throw new UnsupportedOperationException("a recipe input is read-only");
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            throw new UnsupportedOperationException("a recipe input is read-only");
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            throw new UnsupportedOperationException("a recipe input is read-only");
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            throw new UnsupportedOperationException("a recipe input is read-only");
        }
    }

    /** View of a CraftingInput as a CraftingContainer. */
    public static final class CraftingView extends InputView implements CraftingContainer {
        private final CraftingInput craftingInput;

        public CraftingView(CraftingInput input) {
            super(input);
            this.craftingInput = input;
        }

        @Override
        public int getWidth() {
            return craftingInput.width();
        }

        @Override
        public int getHeight() {
            return craftingInput.height();
        }

        @Override
        public java.util.List<ItemStack> getItems() {
            return craftingInput.items();
        }

        @Override
        public void fillStackedContents(StackedItemContents contents) {
            for (ItemStack stack : getItems()) {
                contents.accountStack(stack);
            }
        }
    }

    /** View of a Container as a RecipeInput. */
    public static final class ContainerInput implements RecipeInput {
        private final Container container;

        public ContainerInput(Container container) {
            this.container = container;
        }

        public Container container() {
            return container;
        }

        @Override
        public int size() {
            return container.getContainerSize();
        }

        @Override
        public ItemStack getItem(int index) {
            return container.getItem(index);
        }
    }
}

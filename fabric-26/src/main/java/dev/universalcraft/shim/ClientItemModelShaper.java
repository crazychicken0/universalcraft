package dev.universalcraft.shim;

import dev.universalcraft.models.ClientModels26;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** ItemModelShaper of before 26.1 (rule "class" in client26-26.rules): an item's own model, before overrides. */
public class ClientItemModelShaper {
    ClientItemModelShaper() {
    }

    /** getItemModel(item): the model of the item's default stack, overrides not applied. */
    public ModelsBakedModel getItemModel(Item item) {
        return ClientModels26.itemModel(new ItemStack(item), null, null, 0, false);
    }

    /** getItemModel(stack): the stack's model, overrides not applied. */
    public ModelsBakedModel getItemModel(ItemStack stack) {
        return ClientModels26.itemModel(stack, null, null, 0, false);
    }

    public ModelManager getModelManager() {
        return Minecraft.getInstance().getModelManager();
    }
}

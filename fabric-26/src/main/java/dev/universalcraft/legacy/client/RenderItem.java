package dev.universalcraft.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** Items in screens, over the game's extractor. */
public class RenderItem {
    static final RenderItem INSTANCE = new RenderItem();
    public float field_77023_b;

    public void func_180450_b(ItemStack stack, int x, int y) {
        if (Draw.graphics != null) Draw.graphics.item(stack, x, y);
    }

    public void func_175042_a(ItemStack stack, int x, int y) {
        func_180450_b(stack, x, y);
    }

    public void func_175030_a(FontRenderer font, ItemStack stack, int x, int y) {
        func_180453_a(font, stack, x, y, null);
    }

    public void func_180453_a(FontRenderer font, ItemStack stack, int x, int y, String text) {
        if (Draw.graphics != null) Draw.graphics.itemDecorations(Minecraft.getInstance().font, stack, x, y, text);
    }
}

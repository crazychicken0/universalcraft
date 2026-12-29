package dev.universalcraft.legacy.client;

import dev.universalcraft.legacy.Container;
import dev.universalcraft.legacy.Slot;

/** 1.12.2's container screen. The slots, the item carried and their tooltips are the game's own. */
public abstract class GuiContainer extends GuiScreen {
    public Container field_147002_h;
    public int field_146999_f = 176;
    public int field_147000_g = 166;
    public int field_147003_i;
    public int field_147009_r;
    /** The game's screen showing this one, and its slots. */
    Runnable slots;

    public GuiContainer(Container container) {
        field_147002_h = container;
    }

    @Override
    public void func_73863_a(int mouseX, int mouseY, float partialTicks) {
        func_146976_a(partialTicks, mouseX, mouseY);
        GlStateManager.func_179117_G();
        super.func_73863_a(mouseX, mouseY, partialTicks);
        if (slots != null) slots.run();
        GlStateManager.func_179094_E();
        GlStateManager.func_179109_b(field_147003_i, field_147009_r, 0);
        func_146979_b(mouseX, mouseY);
        GlStateManager.func_179121_F();
    }

    protected abstract void func_146976_a(float partialTicks, int mouseX, int mouseY);

    protected void func_146979_b(int mouseX, int mouseY) {
    }

    protected void func_191948_b(int mouseX, int mouseY) {
        // the game shows the hovered slot's tooltip itself
    }

    protected boolean func_146978_c(int left, int top, int width, int height, int x, int y) {
        x -= field_147003_i;
        y -= field_147009_r;
        return x >= left - 1 && x < left + width + 1 && y >= top - 1 && y < top + height + 1;
    }

    public int getGuiLeft() {
        return field_147003_i;
    }

    public int getGuiTop() {
        return field_147009_r;
    }

    public int getXSize() {
        return field_146999_f;
    }

    public int getYSize() {
        return field_147000_g;
    }
}

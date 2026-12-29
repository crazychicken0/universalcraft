package dev.universalcraft.legacy.client;

import dev.universalcraft.legacy.ContainerChest;
import dev.universalcraft.legacy.IInventory;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** The chest screen mods reuse for inventories of their own. */
public class GuiChest extends GuiContainer {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private final IInventory upper;
    private final IInventory lower;
    private final int rows;

    public GuiChest(IInventory upper, IInventory lower) {
        super(new ContainerChest(upper, lower, Minecraft.getInstance().player));
        this.upper = upper;
        this.lower = lower;
        rows = lower.func_70302_i_() / 9;
        field_147000_g = 114 + rows * 18;
    }

    @Override
    public void func_73863_a(int mouseX, int mouseY, float partialTicks) {
        func_146276_q_();
        super.func_73863_a(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void func_146979_b(int mouseX, int mouseY) {
        field_146289_q.func_78276_b(lower.func_145748_c_().getString(), 8, 6, 0x404040);
        field_146289_q.func_78276_b(upper.func_145748_c_().getString(), 8, field_147000_g - 94, 0x404040);
    }

    @Override
    protected void func_146976_a(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.func_179117_G();
        TextureManager.INSTANCE.func_110577_a(TEXTURE);
        func_73729_b(field_147003_i, field_147009_r, 0, 0, field_146999_f, rows * 18 + 17);
        func_73729_b(field_147003_i, field_147009_r + rows * 18 + 17, 0, 126, field_146999_f, 96);
    }
}

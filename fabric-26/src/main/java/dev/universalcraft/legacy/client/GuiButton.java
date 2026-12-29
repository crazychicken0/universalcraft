package dev.universalcraft.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/** 1.12.2's button, drawn with today's button sprites. */
public class GuiButton extends Gui {
    public int field_146120_f;
    public int field_146121_g;
    public int field_146128_h;
    public int field_146129_i;
    public String field_146126_j;
    public int field_146127_k;
    public boolean field_146124_l = true;
    public boolean field_146125_m = true;
    public boolean field_146123_n;

    public GuiButton(int id, int x, int y, String text) {
        this(id, x, y, 200, 20, text);
    }

    public GuiButton(int id, int x, int y, int width, int height, String text) {
        field_146127_k = id;
        field_146128_h = x;
        field_146129_i = y;
        field_146120_f = width;
        field_146121_g = height;
        field_146126_j = text;
    }

    private boolean over(int x, int y) {
        return x >= field_146128_h && y >= field_146129_i && x < field_146128_h + field_146120_f && y < field_146129_i + field_146121_g;
    }

    public void func_191745_a(Minecraft minecraft, int mouseX, int mouseY, float partialTicks) {
        if (!field_146125_m || Draw.graphics == null) return;
        field_146123_n = over(mouseX, mouseY);
        String sprite = !field_146124_l ? "widget/button_disabled" : field_146123_n ? "widget/button_highlighted" : "widget/button";
        Draw.graphics.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace(sprite), field_146128_h, field_146129_i, field_146120_f, field_146121_g);
        func_146119_b(minecraft, mouseX, mouseY);
        int color = !field_146124_l ? 0xA0A0A0 : field_146123_n ? 0xFFFFA0 : 0xE0E0E0;
        func_73732_a(FontRenderer.INSTANCE, field_146126_j, field_146128_h + field_146120_f / 2, field_146129_i + (field_146121_g - 8) / 2, color);
    }

    public int func_146114_a(boolean over) {
        return !field_146124_l ? 0 : over ? 2 : 1;
    }

    protected void func_146119_b(Minecraft minecraft, int mouseX, int mouseY) {
    }

    public void func_146118_a(int mouseX, int mouseY) {
    }

    public boolean func_146116_c(Minecraft minecraft, int mouseX, int mouseY) {
        return field_146124_l && field_146125_m && over(mouseX, mouseY);
    }

    public boolean func_146115_a() {
        return field_146123_n;
    }

    public int func_146117_b() {
        return field_146120_f;
    }

    public void func_175211_a(int width) {
        field_146120_f = width;
    }

    void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
    }
}

package dev.universalcraft.gui.mixin;

import dev.universalcraft.shim.GuiContainerHooks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Until 26.1 a container screen drew its texture in renderBg(graphics, partialTick, mouseX, mouseY), which the game
 * called right after the screen's background. 26.4 dropped the method; screens override extractBackground instead.
 * This calls old mods' renderBg (renamed universalcraft$renderBg by gui26.rules) where render draws the contents,
 * and keeps the other container screen methods old screens call or override (see gui26.rules).
 */
@Mixin(AbstractContainerScreen.class)
abstract class GuiContainerMixin extends Screen implements GuiContainerHooks {
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Shadow @org.spongepowered.asm.mixin.Final protected int imageWidth;
    @Shadow @org.spongepowered.asm.mixin.Final protected int imageHeight;

    // Forge's and NeoForge's accessors, which add-ons to other screens use too.
    public int getGuiLeft() { return leftPos; }
    public int getGuiTop() { return topPos; }
    public int getXSize() { return imageWidth; }
    public int getYSize() { return imageHeight; }

    private GuiContainerMixin(Component title) { super(title); }

    @Shadow protected abstract boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY);

    // At the start of render, not after the background: until 1.21.5 renderBg ran inside render (through super.render),
    // and screens that change leftPos and imageWidth only while they render (Mantle's side panels) rely on that.
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void universalcraft$background(GuiGraphicsExtractor g, CallbackInfo ci) {
        universalcraft$renderBg(g, g.partialTicks(), g.mouseX(), g.mouseY());
    }

    protected void universalcraft$renderBg(GuiGraphicsExtractor g, float partialTick, int mouseX, int mouseY) {}

    /**
     * Old renderTooltip(graphics, mouseX, mouseY), renamed by gui26.rules. Old screens call it themselves from render and
     * override it to add their own tooltips; the game's version drew the hovered slot's tooltip, which slot widgets
     * show by themselves on 26.4, so the base has nothing left to do.
     */
    protected void universalcraft$renderTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {}

    @Override
    public boolean universalcraft$isHovering(Slot slot, double mouseX, double mouseY) {
        return isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY);
    }

    @Override
    public int universalcraft$leftPos() { return leftPos; }

    @Override
    public int universalcraft$topPos() { return topPos; }
}

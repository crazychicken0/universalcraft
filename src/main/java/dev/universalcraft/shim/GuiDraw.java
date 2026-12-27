package dev.universalcraft.shim;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * GuiGraphics as mods made for 1.20 to 1.21.8 call it, on 1.21.10 (rules in gui.rules).
 *
 * <p>Since 1.21.6 GuiGraphics only records what to draw: there is no z (order of submission and strata decide what
 * is on top, so z arguments are dropped), no buffer to flush, no shader colour (the colour is an argument; the old
 * global tint, set by setColor or RenderSystem.setShaderColor, is kept here and given to the draws below), and text
 * whose colour has alpha 0 is skipped, where older fonts drew it opaque.
 */
public final class GuiDraw {
    private GuiDraw() {}

    // ---- the old global tint (GuiGraphics.setColor, RenderSystem.setShaderColor) ----
    private static float tr = 1, tg = 1, tb = 1, ta = 1;

    public static void setColor(GuiGraphics g, float r, float gr, float b, float a) { shaderColor(r, gr, b, a); }
    public static void shaderColor(float r, float g, float b, float a) { tr = r; tg = g; tb = b; ta = a; }
    /** The tint as ARGB, white when none is set. */
    public static int tint() { return argb(tr, tg, tb, ta); }

    static int argb(float r, float g, float b, float a) {
        return clamp(a) << 24 | clamp(r) << 16 | clamp(g) << 8 | clamp(b);
    }

    private static int clamp(float c) { return Math.max(0, Math.min(255, Math.round(c * 255))); }

    /** A colour as the old shaders drew it: multiplied by the tint. */
    public static int tinted(int argb) {
        if (tr == 1 && tg == 1 && tb == 1 && ta == 1) return argb;
        int a = Math.round((argb >>> 24) * ta), r = Math.round((argb >> 16 & 255) * tr);
        int g = Math.round((argb >> 8 & 255) * tg), b = Math.round((argb & 255) * tb);
        return Math.min(a, 255) << 24 | Math.min(r, 255) << 16 | Math.min(g, 255) << 8 | Math.min(b, 255);
    }

    /** Old fonts drew a colour with no alpha bits as opaque; text with alpha 0 is now skipped. */
    public static int textColor(int color) { return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color; }

    // ---- pose, flush ----
    public static PoseStack pose(GuiGraphics g) { return GuiPose.of(g); }
    /** Nothing is buffered any more: draws are recorded in order and drawn after the screen has run. */
    public static void flush(GuiGraphics g) {}
    public static void drawManaged(GuiGraphics g, Runnable r) { r.run(); }

    // ---- textured quads before 1.21.2 (texture, no pipeline) ----
    /** blit(texture, x, y, u, v, width, height): a 256 x 256 texture. */
    public static void blit256(GuiGraphics g, ResourceLocation tex, int x, int y, int u, int v, int w, int h) {
        if (iconsSheet(g, tex, x, y, u, v, w, h)) return;
        g.blit(GuiBlend.textured(), tex, x, y, u, v, w, h, 256, 256, tint());
    }

    /** A region of the old icons.png drawn as the sprite that replaced it (GuiIcons); false if it is not one. */
    private static boolean iconsSheet(GuiGraphics g, ResourceLocation tex, int x, int y, int u, int v, int w, int h) {
        if (!GuiIcons.isSheet(tex)) return false;
        GuiIcons.Cell c = GuiIcons.find(u, v, w, h);
        if (c == null) return false;
        g.blitSprite(GuiBlend.textured(), GuiIcons.sprite(c), c.w(), c.h(), u - c.u(), v - c.v(), x, y, w, h, tint());
        return true;
    }

    public static void blitSized(GuiGraphics g, ResourceLocation tex, int x, int y, float u, float v, int w, int h, int texW, int texH) {
        g.blit(GuiBlend.textured(), tex, x, y, u, v, w, h, texW, texH, tint());
    }

    public static void blitZ(GuiGraphics g, ResourceLocation tex, int x, int y, int z, float u, float v, int w, int h, int texW, int texH) {
        g.blit(GuiBlend.textured(), tex, x, y, u, v, w, h, texW, texH, tint());
    }

    /** blit(texture, x, y, width, height, u, v, uWidth, vHeight, texWidth, texHeight): scaled. */
    public static void blitScaled(GuiGraphics g, ResourceLocation tex, int x, int y, int w, int h, float u, float v, int uW, int vH, int texW, int texH) {
        g.blit(GuiBlend.textured(), tex, x, y, u, v, w, h, uW, vH, texW, texH, tint());
    }

    private static final int UV = 1 << 16;

    /** innerBlit(texture, x1, x2, y1, y2, z, u0, u1, v0, v1): corners and texture coordinates from 0 to 1. */
    public static void innerBlit(GuiGraphics g, ResourceLocation tex, int x1, int x2, int y1, int y2, int z, float u0, float u1, float v0, float v1) {
        uvBlit(g, tex, x1, x2, y1, y2, u0, u1, v0, v1, tint());
    }

    public static void innerBlitColor(GuiGraphics g, ResourceLocation tex, int x1, int x2, int y1, int y2, int z, float u0, float u1, float v0, float v1,
                                      float r, float gr, float b, float a) {
        uvBlit(g, tex, x1, x2, y1, y2, u0, u1, v0, v1, tinted(argb(r, gr, b, a)));
    }

    private static void uvBlit(GuiGraphics g, ResourceLocation tex, int x1, int x2, int y1, int y2, float u0, float u1, float v0, float v1, int color) {
        if (color == -1 && GuiBlend.isDefault()) { g.blit(tex, x1, y1, x2, y2, u0, u1, v0, v1); return; }
        // the same quad through the public coloured blit, its texture coordinates on a 65536 grid
        g.blit(GuiBlend.textured(), tex, x1, y1, u0 * UV, v0 * UV, x2 - x1, y2 - y1,
                Math.round((u1 - u0) * UV), Math.round((v1 - v0) * UV), UV, UV, color);
    }

    /** blit(x, y, z, width, height, sprite) */
    public static void blitSpriteOld(GuiGraphics g, int x, int y, int z, int w, int h, TextureAtlasSprite sprite) {
        g.blitSprite(GuiBlend.textured(), sprite, x, y, w, h, tint());
    }

    public static void blitSpriteOldColor(GuiGraphics g, int x, int y, int z, int w, int h, TextureAtlasSprite sprite, float r, float gr, float b, float a) {
        g.blitSprite(GuiBlend.textured(), sprite, x, y, w, h, tinted(argb(r, gr, b, a)));
    }

    // ---- GUI sprites, 1.20.2 to 1.21.1 (no pipeline) ----
    public static void sprite(GuiGraphics g, ResourceLocation id, int x, int y, int w, int h) {
        g.blitSprite(GuiBlend.textured(), id, x, y, w, h, tint());
    }

    public static void spriteZ(GuiGraphics g, ResourceLocation id, int x, int y, int z, int w, int h) {
        g.blitSprite(GuiBlend.textured(), id, x, y, w, h, tint());
    }

    public static void spritePart(GuiGraphics g, ResourceLocation id, int texW, int texH, int u, int v, int x, int y, int w, int h) {
        g.blitSprite(GuiBlend.textured(), id, texW, texH, u, v, x, y, w, h, tint());
    }

    public static void spritePartZ(GuiGraphics g, ResourceLocation id, int texW, int texH, int u, int v, int x, int y, int z, int w, int h) {
        g.blitSprite(GuiBlend.textured(), id, texW, texH, u, v, x, y, w, h, tint());
    }

    // ---- 1.21.2 to 1.21.5: a Function from texture to RenderType picked the shader ----
    static RenderPipeline pipeline(Function<ResourceLocation, RenderType> type, ResourceLocation tex) {
        return GuiTypes.pipelineOf(type.apply(tex));
    }

    public static void fnBlit(GuiGraphics g, Function<ResourceLocation, RenderType> type, ResourceLocation tex, int x, int y, float u, float v, int w, int h, int texW, int texH) {
        g.blit(pipeline(type, tex), tex, x, y, u, v, w, h, texW, texH, tint());
    }

    public static void fnBlitColor(GuiGraphics g, Function<ResourceLocation, RenderType> type, ResourceLocation tex, int x, int y, float u, float v, int w, int h, int texW, int texH, int color) {
        g.blit(pipeline(type, tex), tex, x, y, u, v, w, h, texW, texH, tinted(color));
    }

    public static void fnBlitScaled(GuiGraphics g, Function<ResourceLocation, RenderType> type, ResourceLocation tex, int x, int y, float u, float v, int w, int h, int uW, int vH, int texW, int texH) {
        g.blit(pipeline(type, tex), tex, x, y, u, v, w, h, uW, vH, texW, texH, tint());
    }

    public static void fnBlitScaledColor(GuiGraphics g, Function<ResourceLocation, RenderType> type, ResourceLocation tex, int x, int y, float u, float v, int w, int h, int uW, int vH, int texW, int texH, int color) {
        g.blit(pipeline(type, tex), tex, x, y, u, v, w, h, uW, vH, texW, texH, tinted(color));
    }

    public static void fnSprite(GuiGraphics g, Function<ResourceLocation, RenderType> type, ResourceLocation id, int x, int y, int w, int h) {
        g.blitSprite(pipeline(type, id), id, x, y, w, h, tint());
    }

    public static void fnSpriteColor(GuiGraphics g, Function<ResourceLocation, RenderType> type, ResourceLocation id, int x, int y, int w, int h, int color) {
        g.blitSprite(pipeline(type, id), id, x, y, w, h, tinted(color));
    }

    public static void fnSpritePart(GuiGraphics g, Function<ResourceLocation, RenderType> type, ResourceLocation id, int texW, int texH, int u, int v, int x, int y, int w, int h) {
        g.blitSprite(pipeline(type, id), id, texW, texH, u, v, x, y, w, h, tint());
    }

    public static void fnAtlasSprite(GuiGraphics g, Function<ResourceLocation, RenderType> type, TextureAtlasSprite s, int x, int y, int w, int h) {
        g.blitSprite(pipeline(type, s.atlasLocation()), s, x, y, w, h, tint());
    }

    public static void fnAtlasSpriteColor(GuiGraphics g, Function<ResourceLocation, RenderType> type, TextureAtlasSprite s, int x, int y, int w, int h, int color) {
        g.blitSprite(pipeline(type, s.atlasLocation()), s, x, y, w, h, tinted(color));
    }

    // ---- fills and lines ----
    public static void hLine(GuiGraphics g, int x1, int x2, int y, int color) { g.hLine(x1, x2, y, tinted(color)); }
    public static void vLine(GuiGraphics g, int x, int y1, int y2, int color) { g.vLine(x, y1, y2, tinted(color)); }
    public static void hLineType(GuiGraphics g, RenderType type, int x1, int x2, int y, int color) {
        if (x2 < x1) { int t = x1; x1 = x2; x2 = t; }
        g.fill(GuiTypes.pipelineOf(type), x1, y, x2 + 1, y + 1, tinted(color));
    }
    public static void vLineType(GuiGraphics g, RenderType type, int x, int y1, int y2, int color) {
        if (y2 < y1) { int t = y1; y1 = y2; y2 = t; }
        g.fill(GuiTypes.pipelineOf(type), x, y1 + 1, x + 1, y2, tinted(color));
    }
    public static void fillZ(GuiGraphics g, int x1, int y1, int x2, int y2, int z, int color) { g.fill(x1, y1, x2, y2, tinted(color)); }
    public static void fillType(GuiGraphics g, RenderType type, int x1, int y1, int x2, int y2, int color) {
        g.fill(GuiTypes.pipelineOf(type), x1, y1, x2, y2, tinted(color));
    }
    public static void fillTypeZ(GuiGraphics g, RenderType type, int x1, int y1, int x2, int y2, int z, int color) {
        g.fill(GuiTypes.pipelineOf(type), x1, y1, x2, y2, tinted(color));
    }
    public static void gradientZ(GuiGraphics g, int x1, int y1, int x2, int y2, int z, int from, int to) {
        g.fillGradient(x1, y1, x2, y2, tinted(from), tinted(to));
    }
    public static void gradientType(GuiGraphics g, RenderType type, int x1, int y1, int x2, int y2, int from, int to, int z) {
        GuiTypes.pipelineOf(type); // only GUI types are accepted; the game draws gradients with its GUI pipeline
        g.fillGradient(x1, y1, x2, y2, tinted(from), tinted(to));
    }
    /** renderOutline(x, y, width, height, color) */
    public static void outline(GuiGraphics g, int x, int y, int w, int h, int color) { g.submitOutline(x, y, w, h, tinted(color)); }

    // ---- text: drawString answered the x after the text (plus one for a shadow) until 1.21.6 ----
    private static int end(Font font, int width, int x, boolean shadow) { return x + width + (shadow ? 1 : 0); }

    public static int string(GuiGraphics g, Font f, String s, int x, int y, int color) { return stringShadow(g, f, s, x, y, color, true); }
    public static int stringShadow(GuiGraphics g, Font f, String s, int x, int y, int color, boolean shadow) {
        if (s == null) return 0;
        g.drawString(f, s, x, y, textColor(color), shadow);
        return end(f, f.width(s), x, shadow);
    }
    public static int text(GuiGraphics g, Font f, Component s, int x, int y, int color) { return textShadow(g, f, s, x, y, color, true); }
    public static int textShadow(GuiGraphics g, Font f, Component s, int x, int y, int color, boolean shadow) {
        g.drawString(f, s, x, y, textColor(color), shadow);
        return end(f, f.width(s), x, shadow);
    }
    public static int seq(GuiGraphics g, Font f, FormattedCharSequence s, int x, int y, int color) { return seqShadow(g, f, s, x, y, color, true); }
    public static int seqShadow(GuiGraphics g, Font f, FormattedCharSequence s, int x, int y, int color, boolean shadow) {
        g.drawString(f, s, x, y, textColor(color), shadow);
        return end(f, f.width(s), x, shadow);
    }
    /** Forge's drawString(font, text, float x, float y, color, shadow). */
    public static int stringAt(GuiGraphics g, Font f, String s, float x, float y, int color, boolean shadow) {
        if (s == null) return 0;
        return seqAt(g, f, net.minecraft.locale.Language.getInstance().getVisualOrder(FormattedText.of(s)), x, y, color, shadow);
    }
    public static int seqAt(GuiGraphics g, Font f, FormattedCharSequence s, float x, float y, int color, boolean shadow) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.drawString(f, s, 0, 0, textColor(color), shadow);
        g.pose().popMatrix();
        return (int) (x + f.width(s)) + (shadow ? 1 : 0);
    }
    public static int backdrop(GuiGraphics g, Font f, Component s, int x, int y, int width, int color) {
        g.drawStringWithBackdrop(f, s, x, y, width, textColor(color));
        return end(f, f.width(s), x, true);
    }
    // Text methods that kept their signature but since 1.21.6 skip colours without alpha (rules marked <1.21.6).
    public static void centered(GuiGraphics g, Font f, String s, int x, int y, int color) { g.drawCenteredString(f, s, x, y, textColor(color)); }
    public static void centeredText(GuiGraphics g, Font f, Component s, int x, int y, int color) { g.drawCenteredString(f, s, x, y, textColor(color)); }
    public static void centeredSeq(GuiGraphics g, Font f, FormattedCharSequence s, int x, int y, int color) { g.drawCenteredString(f, s, x, y, textColor(color)); }
    public static void wordWrap(GuiGraphics g, Font f, FormattedText s, int x, int y, int width, int color) { g.drawWordWrap(f, s, x, y, width, textColor(color)); }
    public static void voidString(GuiGraphics g, Font f, String s, int x, int y, int color) { g.drawString(f, s, x, y, textColor(color)); }
    public static void voidStringShadow(GuiGraphics g, Font f, String s, int x, int y, int color, boolean shadow) { g.drawString(f, s, x, y, textColor(color), shadow); }
    public static void voidText(GuiGraphics g, Font f, Component s, int x, int y, int color) { g.drawString(f, s, x, y, textColor(color)); }
    public static void voidTextShadow(GuiGraphics g, Font f, Component s, int x, int y, int color, boolean shadow) { g.drawString(f, s, x, y, textColor(color), shadow); }
    public static void voidSeq(GuiGraphics g, Font f, FormattedCharSequence s, int x, int y, int color) { g.drawString(f, s, x, y, textColor(color)); }
    public static void voidSeqShadow(GuiGraphics g, Font f, FormattedCharSequence s, int x, int y, int color, boolean shadow) { g.drawString(f, s, x, y, textColor(color), shadow); }

    // ---- items ----
    public static void itemZ(GuiGraphics g, ItemStack stack, int x, int y, int seed, int z) { g.renderItem(stack, x, y, seed); }
    public static void itemFor(GuiGraphics g, LivingEntity e, Level level, ItemStack stack, int x, int y, int seed) { g.renderItem(e, stack, x, y, seed); }
    public static void itemForZ(GuiGraphics g, LivingEntity e, Level level, ItemStack stack, int x, int y, int seed, int z) { g.renderItem(e, stack, x, y, seed); }

    // ---- tooltips: drawn at the end of the frame now, above everything, as the old z of 400 put them ----
    public static void tooltipWith(GuiGraphics g, Font f, List<Component> lines, Optional<TooltipComponent> image, int x, int y) {
        g.setTooltipForNextFrame(f, lines, image, x, y);
    }
    public static void tooltipPositioned(GuiGraphics g, Font f, List<FormattedCharSequence> lines, ClientTooltipPositioner pos, int x, int y) {
        g.setTooltipForNextFrame(f, lines, pos, x, y, false);
    }
    /** renderTooltipInternal drew at once, above what came before; a new stratum does that now. */
    public static void tooltipNow(GuiGraphics g, Font f, List<ClientTooltipComponent> parts, int x, int y, ClientTooltipPositioner pos) {
        g.nextStratum();
        g.renderTooltip(f, parts, x, y, pos, null);
    }
}

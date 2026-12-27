package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * GuiDraw for 26.4, where GuiGraphics became GuiGraphicsExtractor (it records draws, as GuiGraphics has since 1.21.6)
 * and its methods were renamed: drawString is text, renderItem is item, hLine is horizontalLine, pipelines are
 * GuiPipelines. Same methods as the 1.21.10 class, less those taking the GUI render types of 1.21.2 to 1.21.5, which
 * 26.4's RenderType cannot stand for (left as blockers).
 */
public final class GuiDraw {
    private GuiDraw() {}

    private static float tr = 1, tg = 1, tb = 1, ta = 1;

    public static void setColor(GuiGraphicsExtractor g, float r, float gr, float b, float a) { shaderColor(r, gr, b, a); }
    public static void shaderColor(float r, float g, float b, float a) { tr = r; tg = g; tb = b; ta = a; }
    public static int tint() { return argb(tr, tg, tb, ta); }

    static int argb(float r, float g, float b, float a) {
        return clamp(a) << 24 | clamp(r) << 16 | clamp(g) << 8 | clamp(b);
    }

    private static int clamp(float c) { return Math.max(0, Math.min(255, Math.round(c * 255))); }

    public static int tinted(int argb) {
        if (tr == 1 && tg == 1 && tb == 1 && ta == 1) return argb;
        int a = Math.round((argb >>> 24) * ta), r = Math.round((argb >> 16 & 255) * tr);
        int g = Math.round((argb >> 8 & 255) * tg), b = Math.round((argb & 255) * tb);
        return Math.min(a, 255) << 24 | Math.min(r, 255) << 16 | Math.min(g, 255) << 8 | Math.min(b, 255);
    }

    public static int textColor(int color) { return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color; }

    public static PoseStack pose(GuiGraphicsExtractor g) { return GuiPose.of(g); }
    public static void flush(GuiGraphicsExtractor g) {}
    public static void drawManaged(GuiGraphicsExtractor g, Runnable r) { r.run(); }

    public static void blit256(GuiGraphicsExtractor g, Identifier tex, int x, int y, int u, int v, int w, int h) {
        if (iconsSheet(g, tex, x, y, u, v, w, h)) return;
        g.blit(GuiBlend.textured(), tex, x, y, u, v, w, h, 256, 256, tint());
    }

    /** A region of the old icons.png drawn as the sprite that replaced it (GuiIcons); false if it is not one. */
    private static boolean iconsSheet(GuiGraphicsExtractor g, Identifier tex, int x, int y, int u, int v, int w, int h) {
        if (!GuiIcons.isSheet(tex)) return false;
        GuiIcons.Cell c = GuiIcons.find(u, v, w, h);
        if (c == null) return false;
        g.blitSprite(GuiBlend.textured(), GuiIcons.sprite(c), c.w(), c.h(), u - c.u(), v - c.v(), x, y, w, h, tint());
        return true;
    }

    public static void blitSized(GuiGraphicsExtractor g, Identifier tex, int x, int y, float u, float v, int w, int h, int texW, int texH) {
        g.blit(GuiBlend.textured(), tex, x, y, u, v, w, h, texW, texH, tint());
    }

    public static void blitZ(GuiGraphicsExtractor g, Identifier tex, int x, int y, int z, float u, float v, int w, int h, int texW, int texH) {
        g.blit(GuiBlend.textured(), tex, x, y, u, v, w, h, texW, texH, tint());
    }

    public static void blitScaled(GuiGraphicsExtractor g, Identifier tex, int x, int y, int w, int h, float u, float v, int uW, int vH, int texW, int texH) {
        g.blit(GuiBlend.textured(), tex, x, y, u, v, w, h, uW, vH, texW, texH, tint());
    }

    private static final int UV = 1 << 16;

    public static void innerBlit(GuiGraphicsExtractor g, Identifier tex, int x1, int x2, int y1, int y2, int z, float u0, float u1, float v0, float v1) {
        uvBlit(g, tex, x1, x2, y1, y2, u0, u1, v0, v1, tint());
    }

    public static void innerBlitColor(GuiGraphicsExtractor g, Identifier tex, int x1, int x2, int y1, int y2, int z, float u0, float u1, float v0, float v1,
                                      float r, float gr, float b, float a) {
        uvBlit(g, tex, x1, x2, y1, y2, u0, u1, v0, v1, tinted(argb(r, gr, b, a)));
    }

    private static void uvBlit(GuiGraphicsExtractor g, Identifier tex, int x1, int x2, int y1, int y2, float u0, float u1, float v0, float v1, int color) {
        if (color == -1 && GuiBlend.isDefault()) { g.blit(tex, x1, y1, x2, y2, u0, u1, v0, v1); return; }
        g.blit(GuiBlend.textured(), tex, x1, y1, u0 * UV, v0 * UV, x2 - x1, y2 - y1,
                Math.round((u1 - u0) * UV), Math.round((v1 - v0) * UV), UV, UV, color);
    }

    public static void blitSpriteOld(GuiGraphicsExtractor g, int x, int y, int z, int w, int h, TextureAtlasSprite sprite) {
        g.blitSprite(GuiBlend.textured(), sprite, x, y, w, h, tint());
    }

    public static void blitSpriteOldColor(GuiGraphicsExtractor g, int x, int y, int z, int w, int h, TextureAtlasSprite sprite, float r, float gr, float b, float a) {
        g.blitSprite(GuiBlend.textured(), sprite, x, y, w, h, tinted(argb(r, gr, b, a)));
    }

    public static void sprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h) {
        g.blitSprite(GuiBlend.textured(), id, x, y, w, h, tint());
    }

    public static void spriteZ(GuiGraphicsExtractor g, Identifier id, int x, int y, int z, int w, int h) {
        g.blitSprite(GuiBlend.textured(), id, x, y, w, h, tint());
    }

    public static void spritePart(GuiGraphicsExtractor g, Identifier id, int texW, int texH, int u, int v, int x, int y, int w, int h) {
        g.blitSprite(GuiBlend.textured(), id, texW, texH, u, v, x, y, w, h, tint());
    }

    public static void spritePartZ(GuiGraphicsExtractor g, Identifier id, int texW, int texH, int u, int v, int x, int y, int z, int w, int h) {
        g.blitSprite(GuiBlend.textured(), id, texW, texH, u, v, x, y, w, h, tint());
    }

    public static void hLine(GuiGraphicsExtractor g, int x1, int x2, int y, int color) { g.horizontalLine(x1, x2, y, tinted(color)); }
    public static void vLine(GuiGraphicsExtractor g, int x, int y1, int y2, int color) { g.verticalLine(x, y1, y2, tinted(color)); }
    public static void fillZ(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int z, int color) { g.fill(x1, y1, x2, y2, tinted(color)); }
    public static void gradientZ(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int z, int from, int to) {
        g.fillGradient(x1, y1, x2, y2, tinted(from), tinted(to));
    }
    public static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) { g.outline(x, y, w, h, tinted(color)); }

    private static int end(int width, int x, boolean shadow) { return x + width + (shadow ? 1 : 0); }

    public static int string(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color) { return stringShadow(g, f, s, x, y, color, true); }
    public static int stringShadow(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color, boolean shadow) {
        if (s == null) return 0;
        g.text(f, s, x, y, textColor(color), shadow);
        return end(f.width(s), x, shadow);
    }
    public static int text(GuiGraphicsExtractor g, Font f, Component s, int x, int y, int color) { return textShadow(g, f, s, x, y, color, true); }
    public static int textShadow(GuiGraphicsExtractor g, Font f, Component s, int x, int y, int color, boolean shadow) {
        g.text(f, s, x, y, textColor(color), shadow);
        return end(f.width(s), x, shadow);
    }
    public static int seq(GuiGraphicsExtractor g, Font f, FormattedCharSequence s, int x, int y, int color) { return seqShadow(g, f, s, x, y, color, true); }
    public static int seqShadow(GuiGraphicsExtractor g, Font f, FormattedCharSequence s, int x, int y, int color, boolean shadow) {
        g.text(f, s, x, y, textColor(color), shadow);
        return end(f.width(s), x, shadow);
    }
    public static int stringAt(GuiGraphicsExtractor g, Font f, String s, float x, float y, int color, boolean shadow) {
        if (s == null) return 0;
        return seqAt(g, f, Language.getInstance().getVisualOrder(FormattedText.of(s)), x, y, color, shadow);
    }
    public static int seqAt(GuiGraphicsExtractor g, Font f, FormattedCharSequence s, float x, float y, int color, boolean shadow) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.text(f, s, 0, 0, textColor(color), shadow);
        g.pose().popMatrix();
        return (int) (x + f.width(s)) + (shadow ? 1 : 0);
    }
    public static int backdrop(GuiGraphicsExtractor g, Font f, Component s, int x, int y, int width, int color) {
        g.textWithBackdrop(f, s, x, y, width, textColor(color));
        return end(f.width(s), x, true);
    }
    public static void centered(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color) { g.centeredText(f, s, x, y, textColor(color)); }
    public static void centeredText(GuiGraphicsExtractor g, Font f, Component s, int x, int y, int color) { g.centeredText(f, s, x, y, textColor(color)); }
    public static void centeredSeq(GuiGraphicsExtractor g, Font f, FormattedCharSequence s, int x, int y, int color) { g.centeredText(f, s, x, y, textColor(color)); }
    public static void wordWrap(GuiGraphicsExtractor g, Font f, FormattedText s, int x, int y, int width, int color) { g.textWithWordWrap(f, s, x, y, width, textColor(color)); }
    public static void voidString(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color) { g.text(f, s, x, y, textColor(color)); }
    public static void voidStringShadow(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color, boolean shadow) { g.text(f, s, x, y, textColor(color), shadow); }
    public static void voidText(GuiGraphicsExtractor g, Font f, Component s, int x, int y, int color) { g.text(f, s, x, y, textColor(color)); }
    public static void voidTextShadow(GuiGraphicsExtractor g, Font f, Component s, int x, int y, int color, boolean shadow) { g.text(f, s, x, y, textColor(color), shadow); }
    public static void voidSeq(GuiGraphicsExtractor g, Font f, FormattedCharSequence s, int x, int y, int color) { g.text(f, s, x, y, textColor(color)); }
    public static void voidSeqShadow(GuiGraphicsExtractor g, Font f, FormattedCharSequence s, int x, int y, int color, boolean shadow) { g.text(f, s, x, y, textColor(color), shadow); }

    public static void itemZ(GuiGraphicsExtractor g, ItemStack stack, int x, int y, int seed, int z) { g.item(stack, x, y, seed); }
    public static void itemFor(GuiGraphicsExtractor g, LivingEntity e, Level level, ItemStack stack, int x, int y, int seed) { g.item(e, stack, x, y, seed); }
    public static void itemForZ(GuiGraphicsExtractor g, LivingEntity e, Level level, ItemStack stack, int x, int y, int seed, int z) { g.item(e, stack, x, y, seed); }

    public static void tooltipWith(GuiGraphicsExtractor g, Font f, List<Component> lines, Optional<TooltipComponent> image, int x, int y) {
        g.setTooltipForNextFrame(f, lines, image, x, y);
    }
    public static void tooltipPositioned(GuiGraphicsExtractor g, Font f, List<FormattedCharSequence> lines, ClientTooltipPositioner pos, int x, int y) {
        g.setTooltipForNextFrame(f, lines, pos, x, y, false);
    }
    public static void tooltipNow(GuiGraphicsExtractor g, Font f, List<ClientTooltipComponent> parts, int x, int y, ClientTooltipPositioner pos) {
        g.nextStratum();
        g.tooltip(f, parts, x, y, pos, null, 0);
    }

    // ---- 26.4 only (gui26.rules): GuiGraphics calls of 1.21.6 to 1.21.11 whose 26.4 names differ in more than name ----
    /** drawWordWrap answered nothing; textWithWordWrap answers the height. */
    public static void wordWrapVoid(GuiGraphicsExtractor g, Font f, FormattedText s, int x, int y, int width, int color) { g.textWithWordWrap(f, s, x, y, width, color); }
    public static void wordWrapVoidShadow(GuiGraphicsExtractor g, Font f, FormattedText s, int x, int y, int width, int color, boolean shadow) { g.textWithWordWrap(f, s, x, y, width, color, shadow); }
    /** textHighlight gained whether to draw it inverted; it always was. */
    public static void textHighlight(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2) { g.textHighlight(x1, y1, x2, y2, true); }
    public static void tooltipParts(GuiGraphicsExtractor g, Font f, List<ClientTooltipComponent> parts, int x, int y, ClientTooltipPositioner pos, Identifier background) {
        g.tooltip(f, parts, x, y, pos, background, 0);
    }

    // ---- 1.21.6-1.21.10 draws named a RenderPipeline; 26.4 takes a GuiPipeline ----

    private static final java.util.Map<com.mojang.blaze3d.pipeline.RenderPipeline, GuiPipeline> PIPELINES = new java.util.concurrent.ConcurrentHashMap<>();

    /** The GUI pipeline for a pipeline an old mod passes: the game's own one, else one wrapping the mod's pipeline. */
    public static GuiPipeline guiPipeline(com.mojang.blaze3d.pipeline.RenderPipeline pipeline) {
        return PIPELINES.computeIfAbsent(pipeline, p -> {
            for (GuiPipeline g : new GuiPipeline[] {GuiPipeline.DEFAULT, GuiPipeline.TEXTURED, GuiPipeline.TEXT_HIGHLIGHT,
                    GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA, GuiPipeline.OPAQUE_TEXTURED_BACKGROUND, GuiPipeline.NAUSEA_OVERLAY,
                    GuiPipeline.INVERT, GuiPipeline.VIGNETTE, GuiPipeline.CROSSHAIR, GuiPipeline.MOJANG_LOGO})
                if (g.pipeline() == p) return g;
            return GuiPipeline.of(() -> p);
        });
    }

    // RenderPipelines.GUI* of 1.21.6-1.21.10: the pipelines behind 26.4's GUI pipelines
    public static com.mojang.blaze3d.pipeline.RenderPipeline pipeGui() { return GuiPipeline.DEFAULT.pipeline(); }
    public static com.mojang.blaze3d.pipeline.RenderPipeline pipeGuiTextured() { return GuiPipeline.TEXTURED.pipeline(); }
    public static com.mojang.blaze3d.pipeline.RenderPipeline pipeGuiTextHighlight() { return GuiPipeline.TEXT_HIGHLIGHT.pipeline(); }
    public static com.mojang.blaze3d.pipeline.RenderPipeline pipeGuiTexturedPremultiplied() { return GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA.pipeline(); }
    public static com.mojang.blaze3d.pipeline.RenderPipeline pipeGuiOpaqueBackground() { return GuiPipeline.OPAQUE_TEXTURED_BACKGROUND.pipeline(); }
    public static com.mojang.blaze3d.pipeline.RenderPipeline pipeGuiNausea() { return GuiPipeline.NAUSEA_OVERLAY.pipeline(); }
    public static com.mojang.blaze3d.pipeline.RenderPipeline pipeGuiInvert() { return GuiPipeline.INVERT.pipeline(); }
    public static com.mojang.blaze3d.pipeline.RenderPipeline pipeVignette() { return GuiPipeline.VIGNETTE.pipeline(); }
    public static com.mojang.blaze3d.pipeline.RenderPipeline pipeCrosshair() { return GuiPipeline.CROSSHAIR.pipeline(); }
    public static com.mojang.blaze3d.pipeline.RenderPipeline pipeMojangLogo() { return GuiPipeline.MOJANG_LOGO.pipeline(); }

    public static void pBlit(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline p, Identifier tex, int x, int y, float u, float v, int w, int h, int texW, int texH) {
        g.blit(guiPipeline(p), tex, x, y, u, v, w, h, texW, texH);
    }

    public static void pBlitColor(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline p, Identifier tex, int x, int y, float u, float v, int w, int h, int texW, int texH, int color) {
        g.blit(guiPipeline(p), tex, x, y, u, v, w, h, texW, texH, color);
    }

    public static void pBlitRegion(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline p, Identifier tex, int x, int y, float u, float v, int w, int h, int uw, int vh, int texW, int texH) {
        g.blit(guiPipeline(p), tex, x, y, u, v, w, h, uw, vh, texW, texH);
    }

    public static void pBlitRegionColor(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline p, Identifier tex, int x, int y, float u, float v, int w, int h, int uw, int vh, int texW, int texH, int color) {
        g.blit(guiPipeline(p), tex, x, y, u, v, w, h, uw, vh, texW, texH, color);
    }

    public static void pSprite(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline p, Identifier sprite, int x, int y, int w, int h) {
        g.blitSprite(guiPipeline(p), sprite, x, y, w, h);
    }

    public static void pSpriteColor(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline p, Identifier sprite, int x, int y, int w, int h, int color) {
        g.blitSprite(guiPipeline(p), sprite, x, y, w, h, color);
    }

    public static void pSpriteAlpha(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline p, Identifier sprite, int x, int y, int w, int h, float alpha) {
        g.blitSprite(guiPipeline(p), sprite, x, y, w, h, alpha);
    }

    public static void pSpritePart(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline p, Identifier sprite, int sw, int sh, int u, int v, int x, int y, int w, int h) {
        g.blitSprite(guiPipeline(p), sprite, sw, sh, u, v, x, y, w, h);
    }

    public static void pSpritePartColor(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline p, Identifier sprite, int sw, int sh, int u, int v, int x, int y, int w, int h, int color) {
        g.blitSprite(guiPipeline(p), sprite, sw, sh, u, v, x, y, w, h, color);
    }

    public static void pAtlasSprite(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline p, TextureAtlasSprite sprite, int x, int y, int w, int h) {
        g.blitSprite(guiPipeline(p), sprite, x, y, w, h);
    }

    public static void pAtlasSpriteColor(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline p, TextureAtlasSprite sprite, int x, int y, int w, int h, int color) {
        g.blitSprite(guiPipeline(p), sprite, x, y, w, h, color);
    }

    public static void pFill(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline p, int x0, int y0, int x1, int y1, int color) {
        g.fill(guiPipeline(p), x0, y0, x1, y1, color);
    }
}
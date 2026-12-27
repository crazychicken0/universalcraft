package dev.universalcraft.shim;

import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.ResourceLocation;

/** Fonts as mods made for 1.20 build them (rules in gui2.rules and gui2-26.rules). */
public final class GuiFonts {
    private GuiFonts() {}

    /**
     * new Font(fonts, filterFishyGlyphs) of 1.20: a font that asks the function for the FontSet of each style's font
     * id. A Font now asks a Provider for glyph sources by FontDescription; a font id is a FontDescription.Resource. Atlas
     * and player-head glyphs (FontDescription kinds added in 1.21.9, which no such mod can name) are looked up as the
     * default font. White effect glyphs (underline, strikethrough) come from the default font's set, as in 1.20.
     */
    public static Font font(Function<ResourceLocation, FontSet> fonts, boolean filterFishyGlyphs) {
        return new Font(new Font.Provider() {
            @Override
            public GlyphSource glyphs(FontDescription description) {
                ResourceLocation id = description instanceof FontDescription.Resource r ? r.id() : FontDescription.DEFAULT.id();
                return fonts.apply(id).source(filterFishyGlyphs);
            }

            @Override
            public EffectGlyph effect() {
                return fonts.apply(FontDescription.DEFAULT.id()).whiteGlyph();
            }
        });
    }

    /** Minecraft.UNIFORM_FONT and ALT_FONT, which 26.4 dropped; the fonts are still minecraft:uniform and minecraft:alt. */
    public static ResourceLocation uniformFont() { return ResourceLocation.withDefaultNamespace("uniform"); }

    public static ResourceLocation altFont() { return ResourceLocation.withDefaultNamespace("alt"); }
}

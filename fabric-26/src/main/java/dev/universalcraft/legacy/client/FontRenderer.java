package dev.universalcraft.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.FormattedText;
import java.util.ArrayList;
import java.util.List;

/** 1.12.2's font renderer over the game's font. */
public class FontRenderer {
    static final FontRenderer INSTANCE = new FontRenderer();
    public int field_78288_b = 9;

    private static net.minecraft.client.gui.Font font() {
        return Minecraft.getInstance().font;
    }

    public int func_78256_a(String text) {
        return text == null ? 0 : font().width(text);
    }

    public int func_78263_a(char c) {
        return font().width(String.valueOf(c));
    }

    public int func_175063_a(String text, float x, float y, int color) {
        return func_175065_a(text, x, y, color, true);
    }

    public int func_78276_b(String text, int x, int y, int color) {
        return func_175065_a(text, x, y, color, false);
    }

    public int func_175065_a(String text, float x, float y, int color, boolean shadow) {
        if (text == null || Draw.graphics == null) return (int) x;
        Draw.graphics.text(font(), text, (int) x, (int) y, Draw.opaque(color), shadow);
        return (int) x + font().width(text);
    }

    public List<String> func_78271_c(String text, int width) {
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\n", -1))
            for (FormattedText part : font().getSplitter().splitLines(line, width, net.minecraft.network.chat.Style.EMPTY)) lines.add(part.getString(Integer.MAX_VALUE));
        return lines;
    }

    public void func_78279_b(String text, int x, int y, int width, int color) {
        for (String line : func_78271_c(text, width)) {
            func_78276_b(line, x, y, color);
            y += field_78288_b;
        }
    }

    public String func_78269_a(String text, int width) {
        return font().plainSubstrByWidth(text, width);
    }
}

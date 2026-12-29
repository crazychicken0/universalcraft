package dev.universalcraft.legacy.client;

/** 1.12.2's Gui: the drawing helpers every screen inherits. */
public class Gui {
    public float field_73735_i;

    public static void func_73734_a(int left, int top, int right, int bottom, int color) {
        if (Draw.graphics != null) Draw.graphics.fill(Math.min(left, right), Math.min(top, bottom), Math.max(left, right), Math.max(top, bottom), color);
    }

    public void func_73733_a(int left, int top, int right, int bottom, int from, int to) {
        if (Draw.graphics != null) Draw.graphics.fillGradient(left, top, right, bottom, from, to);
    }

    public void func_73729_b(int x, int y, int u, int v, int width, int height) {
        Draw.blit(x, y, u, v, width, height, width, height, 256, 256);
    }

    public static void func_146110_a(int x, int y, float u, float v, int width, int height, float textureWidth, float textureHeight) {
        Draw.blit(x, y, u, v, width, height, width, height, (int) textureWidth, (int) textureHeight);
    }

    public static void func_152125_a(int x, int y, float u, float v, int regionWidth, int regionHeight, int width, int height, float textureWidth, float textureHeight) {
        Draw.blit(x, y, u, v, width, height, regionWidth, regionHeight, (int) textureWidth, (int) textureHeight);
    }

    public void func_73732_a(FontRenderer font, String text, int x, int y, int color) {
        font.func_175063_a(text, x - font.func_78256_a(text) / 2, y, color);
    }

    public void func_73731_b(FontRenderer font, String text, int x, int y, int color) {
        font.func_175063_a(text, x, y, color);
    }

    public void func_73730_a(int startX, int endX, int y, int color) {
        func_73734_a(Math.min(startX, endX), y, Math.max(startX, endX) + 1, y + 1, color);
    }

    public void func_73728_b(int x, int startY, int endY, int color) {
        func_73734_a(x, Math.min(startY, endY) + 1, x + 1, Math.max(startY, endY), color);
    }
}

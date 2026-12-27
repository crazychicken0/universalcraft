package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.BufferBuilder;

/**
 * Stands in for Tesselator on 26.4, which has none (rule in gui3-26.rules); its members are those of 1.20.1 under
 * their 26.4 names, as old mods call them. Each Tesselator had its own builder, drawn by end().
 */
public final class GuiTesselator {
    private static final GuiTesselator INSTANCE = new GuiTesselator();
    private final GuiImmediateBuilder builder = new GuiImmediateBuilder();

    public GuiTesselator() {}

    public GuiTesselator(int capacity) {}

    public static GuiTesselator getInstance() { return INSTANCE; }

    public BufferBuilder getBuilder() { return builder; }

    public void end() { GuiImmediate.drawWithShader(GuiImmediate.end(builder)); }
}

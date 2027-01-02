package dev.universalcraft.shim;

import org.joml.Matrix4f;

/**
 * RenderSystem's global graphics state, which 26.4 keeps in each render type's pipeline: setting it does nothing. What
 * depends on it (a scope's stencil) is drawn without it.
 */
public final class NeoGl {
    private NeoGl() {}

    public static Matrix4f getModelViewMatrix() {
        return new Matrix4f(com.mojang.blaze3d.systems.RenderSystem.getModelViewStack());
    }

    public static Matrix4f getProjectionMatrix() {
        return new Matrix4f();
    }

    public static int getShaderTexture(int unit) {
        return 0;
    }

    public static void activeTexture(int a) {}

    public static void applyModelViewMatrix() {}

    public static void clear(int a, boolean b) {}

    public static void clearColor(float a, float b, float c, float d) {}

    public static void clearDepth(double a) {}

    public static void clearStencil(int a) {}

    public static void depthFunc(int a) {}

    public static void depthMask(boolean a) {}

    public static void disablePolygonOffset() {}

    public static void disableScissor() {}

    public static void enablePolygonOffset() {}

    public static void enableScissor(int a, int b, int c, int d) {}

    public static void polygonOffset(float a, float b) {}

    public static void resetTextureMatrix() {}

    public static void setShaderTexture(int a, int b) {}

    public static void stencilFunc(int a, int b, int c) {}

    public static void stencilMask(int a) {}

    public static void stencilOp(int a, int b, int c) {}

    public static void viewport(int a, int b, int c, int d) {}
}

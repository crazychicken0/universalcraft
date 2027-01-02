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

    private static org.lwjgl.opengl.GLCapabilities none;

    /**
     * GL.getCapabilities(), which throws where there is no OpenGL context: a list with nothing in it, so that a mod takes
     * the drawing path that needs no OpenGL feature.
     */
    public static synchronized org.lwjgl.opengl.GLCapabilities getCapabilities() {
        if (none == null) {
            try {
                var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
                field.setAccessible(true);
                none = (org.lwjgl.opengl.GLCapabilities) ((sun.misc.Unsafe) field.get(null)).allocateInstance(org.lwjgl.opengl.GLCapabilities.class);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return none;
    }

    public static void texParameter(int a, int b, int c) {}

    public static void bindTexture(int a) {}
}

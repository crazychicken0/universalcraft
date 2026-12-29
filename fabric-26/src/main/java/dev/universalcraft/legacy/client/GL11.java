package dev.universalcraft.legacy.client;

/** The LWJGL 2 calls old screens make directly: the colour and the 2D transform; raw drawing has no GL to go to. */
public final class GL11 {
    public static void glColor4f(float red, float green, float blue, float alpha) {
        GlStateManager.func_179131_c(red, green, blue, alpha);
    }

    public static void glPushMatrix() {
        Draw.push();
    }

    public static void glPopMatrix() {
        Draw.pop();
    }

    public static void glTranslatef(float x, float y, float z) {
        GlStateManager.func_179109_b(x, y, z);
    }

    public static void glTranslated(double x, double y, double z) {
        GlStateManager.func_179137_b(x, y, z);
    }

    public static void glScalef(float x, float y, float z) {
        GlStateManager.func_179152_a(x, y, z);
    }

    public static void glRotatef(float angle, float x, float y, float z) {
        GlStateManager.func_179114_b(angle, x, y, z);
    }

    public static void glRotated(double angle, double x, double y, double z) {
        GlStateManager.func_179114_b((float) angle, (float) x, (float) y, (float) z);
    }

    public static void glEnable(int what) { }
    public static void glDisable(int what) { }
}

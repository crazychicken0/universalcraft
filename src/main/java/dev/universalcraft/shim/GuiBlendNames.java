package dev.universalcraft.shim;

/** The blend functions GuiBlend knows, by the names of their colour factors; plain Java, the same on every target. */
public final class GuiBlendNames {
    private GuiBlendNames() {}

    public static final String DEFAULT = "SRC_ALPHA/ONE_MINUS_SRC_ALPHA";
    public static final int TRANSLUCENT = 0, INVERT = 1, PREMULTIPLIED = 2, OTHER = 3;

    public static int kind(String function) {
        return switch (function) {
            case DEFAULT -> TRANSLUCENT;
            case "ONE_MINUS_DST_COLOR/ONE_MINUS_SRC_COLOR" -> INVERT;
            case "ONE/ONE_MINUS_SRC_ALPHA" -> PREMULTIPLIED;
            default -> OTHER;
        };
    }

    /** The factor name of a GL blend constant (GL_ZERO, GL_ONE, GL_SRC_COLOR ... GL_ONE_MINUS_DST_COLOR). */
    public static String gl(int factor) {
        return switch (factor) {
            case 0 -> "ZERO";
            case 1 -> "ONE";
            case 0x300 -> "SRC_COLOR";
            case 0x301 -> "ONE_MINUS_SRC_COLOR";
            case 0x302 -> "SRC_ALPHA";
            case 0x303 -> "ONE_MINUS_SRC_ALPHA";
            case 0x304 -> "DST_ALPHA";
            case 0x305 -> "ONE_MINUS_DST_ALPHA";
            case 0x306 -> "DST_COLOR";
            case 0x307 -> "ONE_MINUS_DST_COLOR";
            case 0x308 -> "SRC_ALPHA_SATURATE";
            default -> "GL_" + Integer.toHexString(factor);
        };
    }

    static UnsupportedOperationException unsupported(String function, String draw) {
        return new UnsupportedOperationException("UniversalCraft: an old mod made " + draw + " GUI draw with the blend function "
                + function + ", which no GUI pipeline of this game has");
    }
}

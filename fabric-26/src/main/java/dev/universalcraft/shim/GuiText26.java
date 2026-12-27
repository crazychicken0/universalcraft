package dev.universalcraft.shim;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.Identifier;

/** Text and texture names gone in 26.4 (gui2-26.rules). */
public final class GuiText26 {
    private GuiText26() {}

    /**
     * ChatFormatting.getByName(name): a formatting by its name, case and anything but letters ignored, or null. The
     * names were the constants' names in lower case, so the constants' names, cleaned the same way, match the same.
     */
    public static ChatFormatting chatFormatting(String name) {
        if (name == null) return null;
        String clean = clean(name);
        for (ChatFormatting f : ChatFormatting.values()) if (clean(f.name()).equals(clean)) return f;
        return null;
    }

    private static String clean(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }

    /** TextureManager.INTENTIONAL_MISSING_TEXTURE: minecraft: with an empty path, a texture nothing provides. */
    public static Identifier intentionalMissingTexture() {
        return Identifier.withDefaultNamespace("");
    }
}
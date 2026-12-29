package dev.universalcraft.legacy.client;

/** The client's translations. */
public final class I18n {
    public static String func_135052_a(String key, Object... args) {
        return net.minecraft.client.resources.language.I18n.get(key, args);
    }

    public static boolean func_188566_a(String key) {
        return net.minecraft.locale.Language.getInstance().has(key);
    }
}

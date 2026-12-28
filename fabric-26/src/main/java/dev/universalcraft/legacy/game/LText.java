package dev.universalcraft.legacy.game;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class LText {
    public static MutableComponent create(String text) {
        return Component.literal(text);
    }

    public static MutableComponent create(String key, Object[] args) {
        return Component.translatable(key, args);
    }

    public static String func_150261_e(Component text) {
        return text.getString();
    }
}

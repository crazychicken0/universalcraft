package dev.universalcraft.shim;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec2;

import java.util.function.UnaryOperator;

/** Small value methods of 1.20.1 that changed their types since; none is client-only. */
public final class S35Values {
    private S35Values() {}

    /** Null for text that is no colour, as before 1.20.3; now the game returns a result with an error. */
    public static TextColor parseColor(String text) {
        return TextColor.parseColor(text).result().orElse(null);
    }

    public static UnaryOperator<Style> styleModifier(Rarity rarity) {
        return style -> style.withColor(rarity.color());
    }

    /** ChatFormatting.getColor(): null for what is no colour. */
    public static Integer color(ChatFormatting formatting) {
        TextColor color = TextColor.fromLegacyFormat(formatting);
        return color == null ? null : color.getValue();
    }

    public static boolean sameVec2(Vec2 a, Vec2 b) {
        return a.x == b.x && a.y == b.y;
    }
}

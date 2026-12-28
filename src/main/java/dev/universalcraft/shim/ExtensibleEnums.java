package dev.universalcraft.shim;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.pathfinder.PathType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.UnaryOperator;

/**
 * Enums that Forge lets mods add values to (IExtensibleEnum), with the {@code create} methods the game does not have
 * (rules in enums.rules). The game's enums cannot grow: records, switches and codecs are built for the values they
 * have. So a new value is the game's own value nearest to what was asked for, and the log says which. Only enums whose
 * value sorts or colours things are here; the others stay reported as missing.
 */
public final class ExtensibleEnums {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");

    private ExtensibleEnums() { }

    private static <E extends Enum<E>> E standIn(String name, E value) {
        LOG.warn("UniversalCraft: the game cannot add {} to {}; {} is used instead", name, value.getDeclaringClass().getSimpleName(), value.name());
        return value;
    }

    /** A recipe book for a mod's machine: the crafting book. */
    public static RecipeBookType recipeBookType(String name) {
        return standIn(name, RecipeBookType.CRAFTING);
    }

    /** The game's rarity of the same colour, else common. */
    public static Rarity rarityByColour(String name, ChatFormatting colour) {
        for (Rarity r : Rarity.values()) if (r.color() == colour) return standIn(name, r);
        return standIn(name, Rarity.COMMON);
    }

    /** A rarity with a style of its own: common. */
    public static Rarity rarityByStyle(String name, UnaryOperator<Style> style) {
        return standIn(name, Rarity.COMMON);
    }

    /** Hostile mobs stay monsters; friendly ones are creatures if they stay (animals), else ambient. */
    public static MobCategory mobCategory(String name, String id, int most, boolean friendly, boolean persistent, int despawnDistance) {
        return standIn(name, !friendly ? MobCategory.MONSTER : persistent ? MobCategory.CREATURE : MobCategory.AMBIENT);
    }

    /** Pathfinding costs: blocked for a negative one, walkable for none, else a game type of the same cost. */
    public static PathType pathType(String name, float malus) {
        if (malus < 0) return standIn(name, PathType.BLOCKED);
        if (malus == 0) return standIn(name, PathType.WALKABLE);
        for (PathType type : PathType.values()) if (type.getMalus() == malus) return standIn(name, type);
        return standIn(name, PathType.DANGER_OTHER);
    }
}
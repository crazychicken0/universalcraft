package dev.universalcraft.legacy.game;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public final class LEnumProperty {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static EnumProperty func_177709_a(String name, Class type) {
        return EnumProperty.create(name, (Class) type);
    }

    /** A direction property with a filter; the filter is Guava's. */
    public static EnumProperty<Direction> func_177712_a(String name, com.google.common.base.Predicate<Direction> allowed) {
        // the game's own predicates (Direction.Plane) are Java's, not Guava's
        if ((Object) allowed instanceof java.util.function.Predicate<?>) {
            @SuppressWarnings("unchecked")
            java.util.function.Predicate<Direction> game = (java.util.function.Predicate<Direction>) (Object) allowed;
            return EnumProperty.create(name, Direction.class, game);
        }
        return EnumProperty.create(name, Direction.class, allowed::apply);
    }
}

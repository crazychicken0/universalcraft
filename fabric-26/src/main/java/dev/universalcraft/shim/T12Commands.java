package dev.universalcraft.shim;

import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.resources.Identifier;

/**
 * 26.4: EntityArgument.entities() and its kin, and IdentifierArgument.id(), now give the Brigadier ArgumentType
 * (the argument wrapped for Brigadier) instead of the argument class itself (call rules in tinkers12-26.rules).
 * Mods only hand the result to Commands.argument or return it as an ArgumentType, so the rule engine leaves out the
 * cast to the old class there (Rules: a value taken right away as the shim's own return type).
 */
public final class T12Commands {
    private T12Commands() { }

    public static ArgumentType<EntitySelector> entity() {
        return EntityArgument.entity();
    }

    public static ArgumentType<EntitySelector> entities() {
        return EntityArgument.entities();
    }

    public static ArgumentType<EntitySelector> player() {
        return EntityArgument.player();
    }

    public static ArgumentType<EntitySelector> players() {
        return EntityArgument.players();
    }

    public static ArgumentType<Identifier> id() {
        return IdentifierArgument.id();
    }
}

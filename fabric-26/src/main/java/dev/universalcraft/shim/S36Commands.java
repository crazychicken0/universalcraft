package dev.universalcraft.shim;

import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Predicate;

/** Commands of mods made before 26.4. */
public final class S36Commands {
    private S36Commands() {}

    /**
     * ArgumentBuilder.requires(predicate). The old game asked it with a CommandSourceStack only. 26.4 also asks it with
     * a player's suggestion context, when it sends a joining player the commands it may use: an old mod's
     * {@code source -> source.hasPermission(2)} then failed to cast, and the player could not join. The predicate is
     * given that player's command source instead, which has the same permissions.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ArgumentBuilder requires(ArgumentBuilder builder, Predicate requirement) {
        return builder.requires(source -> requirement.test(source instanceof ServerPlayerSuggestionContext s
                && s.entity() instanceof ServerPlayer player ? player.createCommandSourceStack() : source));
    }

    // Mods call it on the two kinds of builder. Brigadier is a library, whose class hierarchy the rules do not see.
    @SuppressWarnings("rawtypes")
    public static ArgumentBuilder literal(LiteralArgumentBuilder builder, Predicate requirement) {
        return requires(builder, requirement);
    }

    @SuppressWarnings("rawtypes")
    public static ArgumentBuilder argument(RequiredArgumentBuilder builder, Predicate requirement) {
        return requires(builder, requirement);
    }
}

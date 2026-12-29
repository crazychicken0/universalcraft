package dev.universalcraft.shim;

import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/**
 * The game's argument factories, which 1.21.1 typed as their own class. Those classes are no argument types any more, and
 * the factories say only that they give one, so a converted mod passes that on.
 */
public final class NeoArguments {
    public static ArgumentType<?> uuid() {
        return UuidArgument.uuid();
    }

    public static ArgumentType<?> entity() {
        return EntityArgument.entity();
    }

    public static ArgumentType<?> entities() {
        return EntityArgument.entities();
    }

    public static ArgumentType<?> player() {
        return EntityArgument.player();
    }

    public static ArgumentType<?> players() {
        return EntityArgument.players();
    }

    public static ArgumentType<?> id() {
        return IdentifierArgument.id();
    }

    public static ArgumentType<?> blockPos() {
        return BlockPosArgument.blockPos();
    }

    public static ArgumentType<?> vec3() {
        return Vec3Argument.vec3();
    }

    public static ArgumentType<?> vec3Centred(boolean center) {
        return Vec3Argument.vec3(center);
    }

    public static ArgumentType<?> rotation() {
        return RotationArgument.rotation();
    }

    public static ArgumentType<?> block(CommandBuildContext context) {
        return BlockStateArgument.block();
    }

    public static <T> ArgumentType<?> resource(CommandBuildContext context, ResourceKey<? extends Registry<T>> registry) {
        return ResourceArgument.resource(registry);
    }
}

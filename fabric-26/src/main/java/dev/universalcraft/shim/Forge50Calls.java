package dev.universalcraft.shim;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;

import java.util.Optional;

/** What Forge mods of round 50 call that the game has since changed. */
public final class Forge50Calls implements net.fabricmc.api.ModInitializer {
    @Override
    public void onInitialize() {
        net.minecraftforge.server.command.EnumArgument.register();
    }

    public static java.util.Date readDate(net.minecraft.network.FriendlyByteBuf buffer) {
        return new java.util.Date(buffer.readLong());
    }

    public static net.minecraft.network.FriendlyByteBuf writeDate(net.minecraft.network.FriendlyByteBuf buffer, java.util.Date date) {
        buffer.writeLong(date.getTime());
        return buffer;
    }

    /** A variant of the given size in pixels. It names no picture, since none was given here. */
    public static PaintingVariant paintingVariant(int width, int height) {
        return new PaintingVariant(Math.max(1, width / 16), Math.max(1, height / 16),
                Identifier.fromNamespaceAndPath("minecraft", "kebab"), Optional.empty(), Optional.empty());
    }
}
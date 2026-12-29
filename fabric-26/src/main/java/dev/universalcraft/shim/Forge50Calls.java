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

    public static net.minecraft.world.phys.BlockHitResult readBlockHit(net.minecraft.network.FriendlyByteBuf buffer) {
        net.minecraft.core.BlockPos pos = buffer.readBlockPos();
        net.minecraft.core.Direction side = buffer.readEnum(net.minecraft.core.Direction.class);
        net.minecraft.world.phys.Vec3 at = new net.minecraft.world.phys.Vec3(pos.getX() + buffer.readFloat(), pos.getY() + buffer.readFloat(),
                pos.getZ() + buffer.readFloat());
        return new net.minecraft.world.phys.BlockHitResult(at, side, pos, buffer.readBoolean());
    }

    public static void writeBlockHit(net.minecraft.network.FriendlyByteBuf buffer, net.minecraft.world.phys.BlockHitResult hit) {
        net.minecraft.core.BlockPos pos = hit.getBlockPos();
        buffer.writeBlockPos(pos);
        buffer.writeEnum(hit.getDirection());
        buffer.writeFloat((float) (hit.getLocation().x - pos.getX()));
        buffer.writeFloat((float) (hit.getLocation().y - pos.getY()));
        buffer.writeFloat((float) (hit.getLocation().z - pos.getZ()));
        buffer.writeBoolean(hit.isInside());
    }

    /** No registry of this name exists, so what a mod would put in it is not registered. */
    public static net.minecraft.resources.ResourceKey<net.minecraft.core.Registry<Object>> scheduleRegistry() {
        return net.minecraft.resources.ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("schedule"));
    }

    public static <T> com.mojang.serialization.Codec<T> unit(T value) {
        return com.mojang.serialization.MapCodec.unit(value).codec();
    }

    public static <T> com.mojang.serialization.Codec<T> unitSupplied(java.util.function.Supplier<T> value) {
        return com.mojang.serialization.MapCodec.unit(value).codec();
    }

    /** A variant of the given size in pixels. It names no picture, since none was given here. */
    public static PaintingVariant paintingVariant(int width, int height) {
        return new PaintingVariant(Math.max(1, width / 16), Math.max(1, height / 16),
                Identifier.fromNamespaceAndPath("minecraft", "kebab"), Optional.empty(), Optional.empty());
    }
}
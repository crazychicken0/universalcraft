package dev.universalcraft.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/** Game calls the Forge layer needs that differ between game versions; fabric-26 has its own copy of this class. */
public final class ForgeGame {
    private ForgeGame() { }

    public static ItemStack bucket(Fluid fluid) {
        return fluid.getBucket().getDefaultInstance();
    }

    /** Whether water placed here boils away, as in the Nether. */
    public static boolean waterEvaporates(Level level, BlockPos pos) {
        return level.dimensionType().ultraWarm();
    }

    public static void removeKey(CompoundTag tag, String key) {
        tag.remove(key);
    }

    /** Throws the stack out in front of the player, as when it does not fit their inventory. */
    public static void drop(Player player, ItemStack stack) {
        player.drop(stack, false);
    }

    public static boolean isWater(net.minecraft.world.level.material.Fluid fluid) {
        return fluid == net.minecraft.world.level.material.Fluids.WATER || fluid == net.minecraft.world.level.material.Fluids.FLOWING_WATER;
    }

    public static boolean isLava(net.minecraft.world.level.material.Fluid fluid) {
        return fluid == net.minecraft.world.level.material.Fluids.LAVA || fluid == net.minecraft.world.level.material.Fluids.FLOWING_LAVA;
    }

    /** The custom data component of a Fabric fluid variant, or null. */
    public static net.minecraft.world.item.component.CustomData customData(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant variant) {
        java.util.Optional<? extends net.minecraft.world.item.component.CustomData> o = variant.getComponents().get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        return o == null ? null : o.orElse(null);
    }

    public static <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> void registerPlay(
            net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<T> type,
            net.minecraft.network.codec.StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, T> codec) {
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S().register(type, codec);
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(type, codec);
    }

    public static java.util.Collection<net.minecraft.server.level.ServerPlayer> players(net.minecraft.server.level.ServerLevel level) {
        return net.fabricmc.fabric.api.networking.v1.PlayerLookup.world(level);
    }
}
package dev.universalcraft.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Prediction;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/** Game calls the Forge layer needs that differ between game versions: the 26.4 versions. */
public final class ForgeGame {
    private ForgeGame() { }

    public static ItemStack bucket(Fluid fluid) {
        return BuiltInRegistries.ITEM.getValue(fluid.getBucket()).getDefaultInstance();
    }

    /** Whether water placed here boils away, as in the Nether; an environment attribute since 26.1. */
    public static boolean waterEvaporates(Level level, BlockPos pos) {
        return level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos);
    }

    public static void removeKey(CompoundTag tag, String key) {
        tag.remove(key);
    }

    /** Throws the stack out in front of the player, as when it does not fit their inventory. */
    public static void drop(Player player, ItemStack stack) {
        player.drop(stack, false, Prediction.SERVER_ONLY);
    }

    /** Since 26.1 flowing water is a state of water rather than a fluid of its own. */
    public static boolean isWater(net.minecraft.world.level.material.Fluid fluid) {
        return fluid == net.minecraft.world.level.material.Fluids.WATER;
    }

    public static boolean isLava(net.minecraft.world.level.material.Fluid fluid) {
        return fluid == net.minecraft.world.level.material.Fluids.LAVA;
    }

    /** The custom data component of a Fabric fluid variant, or null; Fabric API gives the full component map on 26.4. */
    public static net.minecraft.world.item.component.CustomData customData(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant variant) {
        return variant.getComponents().get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
    }

    public static <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> void registerPlay(
            net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<T> type,
            net.minecraft.network.codec.StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, T> codec) {
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.serverboundPlay().register(type, codec);
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(type, codec);
    }

    public static java.util.Collection<net.minecraft.server.level.ServerPlayer> players(net.minecraft.server.level.ServerLevel level) {
        return net.fabricmc.fabric.api.networking.v1.PlayerLookup.level(level);
    }
}
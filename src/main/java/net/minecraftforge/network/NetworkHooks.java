package net.minecraftforge.network;

import dev.universalcraft.forge.ForgeMenus;
import dev.universalcraft.forge.ForgeSpawnData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;

import java.util.function.Consumer;

/** Forge's network hooks that mods call: entity spawn packets with extra data, and menus opened with data. */
public class NetworkHooks {
    /** The spawn packet of an entity, carrying its IEntityAdditionalSpawnData and choosing its custom client factory. */
    public static Packet<ClientGamePacketListener> getEntitySpawningPacket(Entity entity) {
        return ForgeSpawnData.spawnPacket(entity);
    }

    public static void openScreen(ServerPlayer player, MenuProvider containerSupplier) {
        openScreen(player, containerSupplier, buf -> { });
    }

    public static void openScreen(ServerPlayer player, MenuProvider containerSupplier, BlockPos pos) {
        openScreen(player, containerSupplier, buf -> buf.writeBlockPos(pos));
    }

    /** Opens the menu as the game does, and gives the client's menu factory what the writer wrote. */
    public static void openScreen(ServerPlayer player, MenuProvider containerSupplier, Consumer<FriendlyByteBuf> extraDataWriter) {
        ForgeMenus.open(player, containerSupplier, extraDataWriter);
    }
}
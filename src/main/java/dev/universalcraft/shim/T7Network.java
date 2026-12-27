package dev.universalcraft.shim;

import dev.universalcraft.forge.ForgeSpawnData;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.EntityType;

import java.util.function.BiFunction;

/** Forge's entity spawning (rules/tinkers7.rules; see ForgeSpawnData) and the spawn packet's renamed getters. */
public final class T7Network {
    private T7Network() { }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static EntityType.Builder setCustomClientFactory(EntityType.Builder builder, BiFunction factory) {
        return ForgeSpawnData.setCustomClientFactory(builder, factory);
    }

    /** ClientboundAddEntityPacket.getXa/getYa/getZa: the velocity, now one vector. */
    public static double velocityX(ClientboundAddEntityPacket p) { return p.getMovement().x; }
    public static double velocityY(ClientboundAddEntityPacket p) { return p.getMovement().y; }
    public static double velocityZ(ClientboundAddEntityPacket p) { return p.getMovement().z; }
}
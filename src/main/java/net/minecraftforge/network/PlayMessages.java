package net.minecraftforge.network;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.UUID;

/** Forge's play messages; only the entity spawn message, which custom client factories are given. */
public class PlayMessages {
    /**
     * What the client knows of an entity spawned with NetworkHooks.getEntitySpawningPacket: the game's spawn packet and
     * the entity's extra spawn data. Angles are packed into bytes and velocities into 1/8000 steps, as Forge sent them.
     */
    public static class SpawnEntity {
        private final ClientboundAddEntityPacket packet;
        private final FriendlyByteBuf buf;

        public SpawnEntity(ClientboundAddEntityPacket packet, FriendlyByteBuf additionalData) {
            this.packet = packet;
            this.buf = additionalData;
        }

        /** The server's entity: never known on the client, as in Forge. */
        public Entity getEntity() {
            return null;
        }

        public int getTypeId() {
            return BuiltInRegistries.ENTITY_TYPE.getId(packet.getType());
        }

        public int getEntityId() {
            return packet.getId();
        }

        public UUID getUuid() {
            return packet.getUUID();
        }

        public double getPosX() {
            return packet.getX();
        }

        public double getPosY() {
            return packet.getY();
        }

        public double getPosZ() {
            return packet.getZ();
        }

        public byte getPitch() {
            return (byte) Mth.floor(packet.getXRot() * 256.0F / 360.0F);
        }

        public byte getYaw() {
            return (byte) Mth.floor(packet.getYRot() * 256.0F / 360.0F);
        }

        public byte getHeadYaw() {
            return (byte) Mth.floor(packet.getYHeadRot() * 256.0F / 360.0F);
        }

        public int getVelX() {
            return (int) (Math.clamp(packet.getMovement().x, -3.9D, 3.9D) * 8000.0D);
        }

        public int getVelY() {
            return (int) (Math.clamp(packet.getMovement().y, -3.9D, 3.9D) * 8000.0D);
        }

        public int getVelZ() {
            return (int) (Math.clamp(packet.getMovement().z, -3.9D, 3.9D) * 8000.0D);
        }

        public FriendlyByteBuf getAdditionalData() {
            return buf;
        }
    }
}
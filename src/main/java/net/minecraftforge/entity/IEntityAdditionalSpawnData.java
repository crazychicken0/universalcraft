package net.minecraftforge.entity;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Forge's extra spawn data of an entity: written on the server into the spawn packet that NetworkHooks makes, and
 * read on the client before the entity joins the client's level (see ForgeSpawnData).
 */
public interface IEntityAdditionalSpawnData {
    void writeSpawnData(FriendlyByteBuf buffer);

    void readSpawnData(FriendlyByteBuf additionalData);
}
package dev.universalcraft.world.mixin26;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.universalcraft.shim.W26MetadataSerializer;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** A mod may both compare a vanilla metadata key by identity and invoke its old parser methods. */
@Mixin(MetadataSectionType.class)
abstract class W26MetadataSectionTypeMixin<T> implements W26MetadataSerializer<T> {
    @Shadow public abstract String name();
    @Shadow public abstract Codec<T> codec();

    @Override
    public String getMetadataSectionName() {
        return name();
    }

    @Override
    public T fromJson(JsonObject json) {
        return codec().parse(JsonOps.INSTANCE, json).getOrThrow();
    }
}

package dev.universalcraft.forge.mixin7;

import dev.universalcraft.forge.ForgeEntityTypeExt;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.function.BiFunction;

/** Forge's custom client factory of an entity type (see ForgeSpawnData). */
@Mixin(EntityType.class)
abstract class T7EntityTypeMixin implements ForgeEntityTypeExt {
    @Unique private BiFunction<?, ?, ?> universalcraft$clientFactory;

    @Override
    public BiFunction<?, ?, ?> universalcraft$clientFactory() {
        return universalcraft$clientFactory;
    }

    @Override
    public void universalcraft$setClientFactory(BiFunction<?, ?, ?> factory) {
        universalcraft$clientFactory = factory;
    }
}
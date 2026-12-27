package dev.universalcraft.b39.mixin;

import dev.universalcraft.b39.Nameable;
import dev.universalcraft.b39.Unnamed;
import dev.universalcraft.forge.ForgeRegistration;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Optional;

/** A block built without an id (see Unnamed): its name and loot table are set again when it is registered. */
@Mixin(BlockBehaviour.class)
abstract class B39BlockMixin implements Nameable {
    @Shadow @Final @Mutable
    protected String descriptionId;
    @Shadow @Final @Mutable
    protected Optional<ResourceKey<LootTable>> drops;
    @Shadow @Final
    protected BlockBehaviour.Properties properties;

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static BlockBehaviour.Properties universalcraft$placeholder(BlockBehaviour.Properties properties) {
        if (((B39BlockPropertiesAccess) properties).universalcraft$id() == null && ForgeRegistration.current(Registries.BLOCK) == null) {
            properties.setId(Unnamed.key(Registries.BLOCK));
        }
        return properties;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void universalcraft$name(ResourceKey<?> key) {
        if (!Unnamed.is(descriptionId) && !Unnamed.is(drops)) return;
        B39BlockPropertiesAccess access = (B39BlockPropertiesAccess) properties;
        ResourceKey<Block> placeholder = access.universalcraft$id();
        properties.setId((ResourceKey<Block>) key);
        descriptionId = access.universalcraft$descriptionId();
        drops = access.universalcraft$drops();
        // Properties are often shared: the next block made from them must be recognised again.
        properties.setId(placeholder);
    }
}

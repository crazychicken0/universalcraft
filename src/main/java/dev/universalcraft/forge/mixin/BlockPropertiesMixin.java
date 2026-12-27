package dev.universalcraft.forge.mixin;

import dev.universalcraft.forge.ForgeRegistration;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives blocks of converted Forge mods the id they are being registered under. */
@Mixin(BlockBehaviour.Properties.class)
abstract class BlockPropertiesMixin {
    @Shadow
    private ResourceKey<Block> id;

    @Inject(method = {"effectiveDescriptionId", "effectiveDrops"}, at = @At("HEAD"))
    private void universalcraft$useRegisteredId(CallbackInfoReturnable<?> info) {
        ResourceKey<Block> current = ForgeRegistration.current(Registries.BLOCK);
        if (current != null) id = current;
    }
}

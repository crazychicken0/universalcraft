package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's BlockEntity.onLoad; Forge's default only asked the client to refresh model data, which the game does itself. */
@Mixin(BlockEntity.class)
abstract class H26BlockEntityMixin implements H26Hooks.BlockEntityHooks {
    @Override
    public void onLoad() {
    }
}

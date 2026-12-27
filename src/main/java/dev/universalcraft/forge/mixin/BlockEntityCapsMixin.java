package dev.universalcraft.forge.mixin;

import dev.universalcraft.forge.ForgeCaps;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's capability methods on block entities. Converted mods override them; the game's containers offer their slots.
 * As in Forge, removing a block entity invalidates its capabilities.
 */
@Mixin(BlockEntity.class)
abstract class BlockEntityCapsMixin implements ICapabilityProvider {
    @Unique
    private ForgeCaps.BlockEntityDefaults universalcraft$defaults;

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (universalcraft$defaults == null) universalcraft$defaults = new ForgeCaps.BlockEntityDefaults();
        LazyOptional<T> own = universalcraft$defaults.get((BlockEntity) (Object) this, cap, side);
        return own.isPresent() ? own : dev.universalcraft.forge.ForgeAttachedCaps.attached(this, cap, side);
    }

    public void invalidateCaps() {
        if (universalcraft$defaults != null) universalcraft$defaults.invalidate();
    }

    @Inject(method = "setRemoved", at = @At("TAIL"))
    private void universalcraft$invalidateCaps(CallbackInfo info) {
        invalidateCaps();
    }
}

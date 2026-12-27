package dev.universalcraft.forge.fluids2.mixin;

import dev.universalcraft.forge.fluids2.Fluids2Entity;
import dev.universalcraft.forge.fluids2.ForgeEntityFluids;

import it.unimi.dsi.fastutil.objects.Object2DoubleArrayMap;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractBoat;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's per-entity fluid type heights and eye type ({@link Fluids2Entity}), filled right after the game's own fluid
 * update (1.21.10: updateInWaterStateAndDoFluidPushing, which Forge patched to do the same work for every type), and
 * Forge's swimming rule for Forge mod fluids. 26.4 has its own copy of this class (fabric-26), for 26.4's fluid update.
 */
@Mixin(Entity.class)
abstract class Fluids2EntityMixin implements Fluids2Entity {
    @Unique private final Object2DoubleMap<FluidType> universalcraft$heights = new Object2DoubleArrayMap<>(2);
    @Unique private FluidType universalcraft$eye = dev.universalcraft.forge.ForgeFluids.EMPTY_TYPE;
    @Unique private boolean universalcraft$wasSwimming;

    @Override
    public Object2DoubleMap<FluidType> universalcraft$typeHeights() {
        return universalcraft$heights;
    }

    @Override
    public FluidType universalcraft$eyeType() {
        return universalcraft$eye;
    }

    @Override
    public void universalcraft$setEyeType(FluidType type) {
        universalcraft$eye = type;
    }

    @Inject(method = "updateInWaterStateAndDoFluidPushing", at = @At("RETURN"))
    private void universalcraft$forgeFluids(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        ForgeEntityFluids.update(self, self.getVehicle() instanceof AbstractBoat);
    }

    @Inject(method = "updateSwimming", at = @At("HEAD"))
    private void universalcraft$swimHead(CallbackInfo ci) {
        universalcraft$wasSwimming = ((Entity) (Object) this).isSwimming();
    }

    /**
     * Forge's updateSwimming also kept an entity swimming while it was in any type it can swim in, and let it start
     * when its eyes were in one. The game's rule covers water; this adds Forge mod types.
     */
    @Inject(method = "updateSwimming", at = @At("TAIL"))
    private void universalcraft$swimTail(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.isSwimming() || !self.isSprinting() || self.isPassenger()) return;
        boolean forge;
        if (universalcraft$wasSwimming) {
            forge = ForgeEntityFluids.inModType(self, type -> type.canSwim(self));
        } else {
            FluidType eyes = ForgeEntityFluids.eyeModType(self);
            forge = eyes != null && eyes.canSwim(self);
        }
        if (forge) self.setSwimming(true);
    }
}

package dev.universalcraft.forge.mixin21;

import dev.universalcraft.forge.T21ItemEntityHook;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ItemEntity.class)
public abstract class T21ItemEntityMixin implements T21ItemEntityHook {
    @Unique
    private int universalcraft$lifespan = 6000;

    public int universalcraft$lifespan() {
        return universalcraft$lifespan;
    }

    public void universalcraft$lifespan(int ticks) {
        universalcraft$lifespan = ticks;
    }

    @ModifyConstant(method = {"tick", "isMergable"}, constant = @Constant(intValue = 6000))
    private int universalcraft$despawnAge(int age) {
        return universalcraft$lifespan;
    }
}
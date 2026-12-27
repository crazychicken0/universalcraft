package dev.universalcraft.forge.mixin21;

import dev.universalcraft.forge.T21ItemHook;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Item.class)
public abstract class T21ItemMixin implements T21ItemHook {
    @Unique
    public boolean universalcraft$canBeHurtBy(DamageSource source) {
        return true;
    }
}
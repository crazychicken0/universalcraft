package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's Entity.getPickedResult with Forge's default, the game's pick result. */
@Mixin(Entity.class)
abstract class H26EntityMixin implements H26Hooks.EntityHooks {
    @Override
    public ItemStack getPickedResult(HitResult target) {
        return ((Entity) (Object) this).getPickResult();
    }
}

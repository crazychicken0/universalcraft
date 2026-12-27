package dev.universalcraft.forge.mixin7;

import dev.universalcraft.forge.ForgeCurativeItems;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;

import java.util.ArrayList;
import java.util.List;

/** Forge's MobEffect.getCurativeItems: by default a new list holding a milk bucket. Mods' overrides replace it. */
@Mixin(MobEffect.class)
abstract class T7MobEffectMixin implements ForgeCurativeItems.Effect {
    @Override
    public List<ItemStack> universalcraft$getCurativeItems() {
        List<ItemStack> ret = new ArrayList<>();
        ret.add(new ItemStack(Items.MILK_BUCKET));
        return ret;
    }
}
package dev.universalcraft.forge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.ForgeTools;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolActions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge sweeps with anything that can perform SWORD_SWEEP, where vanilla asks for a sword. */
@Mixin(Player.class)
abstract class ForgeSweepMixin {
    @WrapOperation(method = "isSweepAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean universalcraft$sweep(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original) {
        boolean vanilla = original.call(stack, tag);
        return tag == ItemTags.SWORDS ? ForgeTools.orCan(vanilla, stack, ToolActions.SWORD_SWEEP) : vanilla;
    }
}
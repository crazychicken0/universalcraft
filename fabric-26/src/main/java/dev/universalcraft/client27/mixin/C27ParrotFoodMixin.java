package dev.universalcraft.client27.mixin;

import dev.universalcraft.shim.C27Animals;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Items that mods added to the ones a parrot is tamed with (see C27Animals). */
@Mixin(Parrot.class)
abstract class C27ParrotFoodMixin {
    @Redirect(method = "mobInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean universalcraft$modFood(ItemStack stack, TagKey<Item> tag) {
        return stack.is(tag) || tag == ItemTags.PARROT_FOOD && C27Animals.parrotFood().contains(stack.getItem());
    }
}
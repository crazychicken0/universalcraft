package dev.universalcraft.world.mixinr26;

import dev.universalcraft.world.R26ItemLoads;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * recipes26: where 1.20.1 called Item.verifyTagAfterLoad (see R26ItemLoads): the constructor that ItemStack's codecs
 * read stacks with; not the network codecs. (transmuteCopy also makes stacks with it, for transmute recipes that
 * 1.20.1 did not have; such a copy is checked again, as a stack of that item read from JSON would have been.)
 */
@Mixin(ItemStack.class)
abstract class R26ItemStackMixin {
    @Inject(method = "<init>(Lnet/minecraft/core/Holder;ILnet/minecraft/core/component/DataComponentPatch;)V", at = @At("TAIL"))
    private void universalcraft$tagLoaded(Holder<Item> item, int count, DataComponentPatch patch, CallbackInfo ci) {
        R26ItemLoads.made((ItemStack) (Object) this);
    }

    @Inject(method = "createOptionalStreamCodec", at = @At("RETURN"), cancellable = true)
    private static void universalcraft$networkReads(StreamCodec<RegistryFriendlyByteBuf, DataComponentPatch> patches,
                                                    CallbackInfoReturnable<StreamCodec<RegistryFriendlyByteBuf, ItemStack>> cir) {
        cir.setReturnValue(R26ItemLoads.networkCodec(cir.getReturnValue()));
    }
}

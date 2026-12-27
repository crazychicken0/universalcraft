package dev.universalcraft.forge.hooks26;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.forge.H26Hooks;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Predicate;
import java.util.stream.Stream;

/** Forge's enchanting table asked the item canApplyAtEnchantingTable for each enchantment; only items overriding it. */
@Mixin(EnchantmentHelper.class)
abstract class H26EnchantingMixin {
    @WrapOperation(method = "getAvailableEnchantmentResults", at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;"))
    private static Stream<Holder<Enchantment>> universalcraft$forgeTable(Stream<Holder<Enchantment>> stream, Predicate<Holder<Enchantment>> filter,
                                                                    Operation<Stream<Holder<Enchantment>>> original, @Local(argsOnly = true) ItemStack stack) {
        if (!H26Hooks.overridesEnchantingTable(stack)) return original.call(stream, filter);
        return original.call(stream, (Predicate<Holder<Enchantment>>) h -> H26Hooks.item(stack.getItem()).canApplyAtEnchantingTable(stack, h.value()));
    }
}

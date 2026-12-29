package dev.universalcraft.mixin.neo26;

import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * A mod's data pack registry can hold an item stack, and those registries are read before items have their components.
 * Such a stack gets them when they are asked for, which is after they are there.
 */
@Mixin(ItemStack.class)
public abstract class UnboundStackMixin {
    @Redirect(method = "<init>(Lnet/minecraft/core/Holder;ILnet/minecraft/core/component/DataComponentPatch;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Holder;components()Lnet/minecraft/core/component/DataComponentMap;"))
    private static DataComponentMap universalcraft$later(Holder<Item> item) {
        try {
            return item.components();
        } catch (RuntimeException unbound) {
            return new DataComponentMap() {
                @Override
                public <T> T get(DataComponentType<? extends T> type) {
                    return item.components().get(type);
                }

                @Override
                public Set<DataComponentType<?>> keySet() {
                    return item.components().keySet();
                }
            };
        }
    }
}

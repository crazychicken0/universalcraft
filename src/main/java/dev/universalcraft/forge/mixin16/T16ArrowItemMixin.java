package dev.universalcraft.forge.mixin16;

import dev.universalcraft.forge.T16Hooks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's ArrowItem.isInfinite with Forge's default; converted mods' arrows override it. */
@Mixin(ArrowItem.class)
abstract class T16ArrowItemMixin implements T16Hooks.ArrowHooks {
    @Override
    public boolean isInfinite(ItemStack stack, ItemStack bow, Player player) {
        return T16Hooks.defaultInfinite((ArrowItem) (Object) this, bow, player);
    }
}

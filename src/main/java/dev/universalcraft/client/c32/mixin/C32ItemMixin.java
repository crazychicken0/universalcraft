package dev.universalcraft.client.c32.mixin;

import dev.universalcraft.client.c32.C32ClientHooks;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.function.Consumer;

/**
 * Forge's client item hooks with Forge's defaults (client32); converted mods' items override them. initializeClient is
 * asked once, the first time the client wants the item's IClientItemExtensions (Forge asked it when the item was made,
 * on the client only; the extensions it hands over are plain objects, so asking later gives the same).
 */
@Mixin(Item.class)
abstract class C32ItemMixin implements C32ClientHooks.ItemHooks {
    @Unique
    private Object universalcraft$itemClient;
    @Unique
    private boolean universalcraft$itemClientAsked;

    @Override
    public void initializeClient(Consumer<?> consumer) {
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Object universalcraft$itemClientExtensions() {
        if (!universalcraft$itemClientAsked) {
            universalcraft$itemClientAsked = true;
            Object[] given = new Object[1];
            initializeClient((Consumer) e -> given[0] = e);
            universalcraft$itemClient = given[0];
        }
        return universalcraft$itemClient;
    }

    @Override
    public int getDefaultTooltipHideFlags(ItemStack stack) {
        return 0;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return C32ClientHooks.defaultReequip(oldStack, newStack);
    }

    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return C32ClientHooks.defaultBreakReset(oldStack, newStack);
    }
}

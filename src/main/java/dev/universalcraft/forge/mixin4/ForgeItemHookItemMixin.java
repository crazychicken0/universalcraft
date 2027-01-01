package dev.universalcraft.forge.mixin4;

import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.Consumer;

/** Forge's item hooks with Forge's default answers, which are the game's own; converted mods' items override them. */
@Mixin(Item.class)
abstract class ForgeItemHookItemMixin implements ForgeItemHooks.ItemAccess {
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return ForgeItemHooks.vanillaMaxStackSize(stack);
    }

    @Override
    public int getDamage(ItemStack stack) {
        return ForgeItemHooks.vanillaDamage(stack);
    }

    @Override
    public void setDamage(ItemStack stack, int damage) {
        ForgeItemHooks.vanillaSetDamage(stack, damage);
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return ForgeItemHooks.vanillaMaxDamage(stack);
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<T> onBroken) {
        return amount;
    }

    @Override
    public void onStopUsing(ItemStack stack, LivingEntity entity, int count) {
    }

    @Override
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        return ForgeItemHooks.defaultCanContinueUsing(oldStack, newStack);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        return false;
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public boolean isNotReplaceableByPickAction(ItemStack stack, Player player, int inventorySlot) {
        return stack.isEnchanted();
    }

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return false;
    }

    @Override
    public @Nullable Entity createEntity(Level level, Entity location, ItemStack stack) {
        return null;
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return canBeDepleted();
    }

    @Override
    public boolean canBeDepleted() {
        return ((Item) (Object) this).components().getOrDefault(DataComponents.MAX_DAMAGE, 0) > 0;
    }

    @Override
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        return false;
    }
}

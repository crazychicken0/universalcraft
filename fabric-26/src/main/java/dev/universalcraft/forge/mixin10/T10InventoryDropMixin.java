package dev.universalcraft.forge.mixin10;

import dev.universalcraft.forge.T10Living;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Collection;

/**
 * 26.4: a player's inventory dropped on death goes to the player's captured drops (LivingDropsEvent), as Forge's
 * ServerPlayer.drop does. 26.4's Inventory.dropAll adds the item entities itself instead of through Player.drop.
 */
@Mixin(Inventory.class)
abstract class T10InventoryDropMixin {
    @Shadow @Final public Player player;

    @Redirect(method = "dropAll", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean universalcraft$capture(Level level, Entity entity) {
        Collection<ItemEntity> captured = ((T10Living.Drops) player).universalcraft$captureDrops();
        if (captured != null && entity instanceof ItemEntity item) return captured.add(item) || true;
        return level.addFreshEntity(entity);
    }
}
package dev.universalcraft.forge.mixin12;

import dev.universalcraft.forge.Tinkers12Trades26;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 26.4: a trade set whose pool a Forge trade event changed picks from that pool (Tinkers12Trades26). */
@Mixin(AbstractVillager.class)
abstract class T12TradeSetMixin {
    @Inject(method = "addOffersFromTradeSet", at = @At("HEAD"), cancellable = true)
    private void universalcraft$forgePool(ServerLevel level, MerchantOffers offers, ResourceKey<TradeSet> key, CallbackInfo ci) {
        if (Tinkers12Trades26.addOffers((AbstractVillager) (Object) this, level, offers, key)) ci.cancel();
    }
}

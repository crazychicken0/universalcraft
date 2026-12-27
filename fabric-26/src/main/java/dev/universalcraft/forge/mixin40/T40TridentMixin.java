package dev.universalcraft.forge.mixin40;

import dev.universalcraft.forge.T40TridentHook;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * tinkers40: up to 1.20.1 a lightning rod called lightning on any trident that said isChanneling(), so a mod's thrown
 * tool could. Since then it is an effect of the item's enchantments, which a mod's channeling is not. The game's own
 * tridents keep the hook false and so strike once, by the enchantment.
 */
@Mixin(ThrownTrident.class)
public abstract class T40TridentMixin implements T40TridentHook {
    @Override
    public boolean universalcraft$isChanneling() {
        return false;
    }

    @Inject(method = "hitBlockEnchantmentEffects", at = @At("TAIL"))
    private void universalcraft$rodLightning(ServerLevel level, BlockHitResult hit, ItemStack weapon, CallbackInfo info) {
        ThrownTrident self = (ThrownTrident) (Object) this;
        BlockPos pos = hit.getBlockPos();
        if (!universalcraft$isChanneling() || !level.isThundering() || !level.canSeeSky(pos.above())
                || !(level.getBlockState(pos).getBlock() instanceof LightningRodBlock)) {
            return;
        }
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt == null) {
            return;
        }
        bolt.snapTo(Vec3.atBottomCenterOf(pos.above()));
        bolt.setCause(self.getOwner() instanceof ServerPlayer player ? player : null);
        level.addFreshEntity(bolt);
        level.playSound(null, pos, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.WEATHER, 5.0F, 1.0F);
    }
}

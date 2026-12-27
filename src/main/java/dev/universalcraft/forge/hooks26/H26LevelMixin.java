package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Forge's Level.addFreshBlockEntities and the onLoad calls at the start of tickBlockEntities; only for classes overriding onLoad. */
@Mixin(Level.class)
abstract class H26LevelMixin implements H26Hooks.FreshBlockEntities {
    @Shadow private boolean tickingBlockEntities;
    @Unique private final List<BlockEntity> universalcraft$fresh = new ArrayList<>();
    @Unique private final List<BlockEntity> universalcraft$pending = new ArrayList<>();
    @Unique private boolean universalcraft$loading;

    @Override
    public void universalcraft$addFresh(Collection<BlockEntity> blockEntities) {
        for (BlockEntity be : blockEntities) {
            if (!H26Hooks.overridesOnLoad(be)) continue;
            (tickingBlockEntities || universalcraft$loading ? universalcraft$pending : universalcraft$fresh).add(be);
        }
    }

    @Inject(method = "tickBlockEntities", at = @At("HEAD"))
    private void universalcraft$loadFresh(CallbackInfo ci) {
        universalcraft$fresh.addAll(universalcraft$pending);
        universalcraft$pending.clear();
        if (universalcraft$fresh.isEmpty()) return;
        universalcraft$loading = true;
        try {
            for (BlockEntity be : universalcraft$fresh) ((H26Hooks.BlockEntityHooks) be).onLoad();
        } finally {
            universalcraft$fresh.clear();
            universalcraft$loading = false;
        }
    }
}

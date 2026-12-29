package dev.universalcraft.backend;

import dev.universalcraft.api.UEntity;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.UInteractEvent;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.ULevelEvent;
import dev.universalcraft.api.UPlayer;
import dev.universalcraft.api.UPos;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Posts the universal events for clicks and for worlds loading, from Fabric's callbacks. */
public final class Interactions implements ModInitializer {
    @Override
    public void onInitialize() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> result(!UEvents.heard(UInteractEvent.class) || player.isSpectator()
                ? null : post(level, UInteractEvent.Kind.USE_BLOCK, player, hand, hit.getBlockPos(), hit.getDirection().get3DDataValue(), null, hit)));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, face) -> result(!UEvents.heard(UInteractEvent.class) || player.isSpectator()
                ? null : post(level, UInteractEvent.Kind.ATTACK_BLOCK, player, hand, pos, face.get3DDataValue(), null, null)));
        UseItemCallback.EVENT.register((player, level, hand) -> result(!UEvents.heard(UInteractEvent.class) || player.isSpectator()
                ? null : post(level, UInteractEvent.Kind.USE_ITEM, player, hand, null, -1, null, null)));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> result(!UEvents.heard(UInteractEvent.class) || player.isSpectator()
                // the callback comes twice for one click, once with where on the entity it was
                || hit != null ? null : post(level, UInteractEvent.Kind.USE_ENTITY, player, hand, null, -1, entity, null)));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> levels(server.getAllLevels(), true));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> levels(server.getAllLevels(), false));
    }

    private static void levels(Iterable<ServerLevel> levels, boolean loading) {
        if (!UEvents.heard(ULevelEvent.class)) return;
        for (ServerLevel level : levels) UEvents.post(new ULevelEvent((ULevel) (Object) level, loading));
    }

    private static UInteractEvent post(Level level, UInteractEvent.Kind kind, Player player, InteractionHand hand, BlockPos pos, int face,
            Entity target, Object hit) {
        return UEvents.post(new UInteractEvent((ULevel) (Object) level, kind, (UPlayer) (Object) player, hand == InteractionHand.OFF_HAND,
                pos == null ? null : (UPos) (Object) pos.immutable(), face, (UEntity) (Object) target, hit));
    }

    private static InteractionResult result(UInteractEvent event) {
        return event != null && event.cancelled() ? InteractionResult.FAIL : InteractionResult.PASS;
    }
}

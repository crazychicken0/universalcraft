package dev.universalcraft.backend;

import dev.universalcraft.api.UEntity;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.UInteractEvent;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.ULevelEvent;
import dev.universalcraft.api.UPlayer;
import dev.universalcraft.api.UPos;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Posts the universal events for clicks and for worlds loading, from Fabric's callbacks. */
public final class Interactions implements ModInitializer {
    @Override
    public void onInitialize() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> result(!UEvents.heard(UInteractEvent.class) || player.isSpectator()
                ? null : post(level, UInteractEvent.Kind.USE_BLOCK, player, hand, hit.getBlockPos(), hit.getDirection().get3DDataValue(), null,
                        hit.getLocation(), hit.isInside())));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, face) -> result(!UEvents.heard(UInteractEvent.class) || player.isSpectator()
                ? null : post(level, UInteractEvent.Kind.ATTACK_BLOCK, player, hand, pos, face.get3DDataValue(), null, null, false)));
        UseItemCallback.EVENT.register((player, level, hand) -> result(!UEvents.heard(UInteractEvent.class) || player.isSpectator()
                ? null : post(level, UInteractEvent.Kind.USE_ITEM, player, hand, null, -1, null, null, false)));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!UEvents.heard(UInteractEvent.class) || player.isSpectator()) return InteractionResult.PASS;
            if (hit == null) return result(post(level, UInteractEvent.Kind.USE_ENTITY, player, hand, null, -1, entity, null, false));
            UInteractEvent at = post(level, UInteractEvent.Kind.USE_ENTITY_AT, player, hand, null, -1, entity, hit.getLocation(), false);
            // Where the game has one call for both, the click on the entity as a whole follows here.
            if (at.cancelled() || Versioned.separateEntityClicks()) return result(at);
            return result(post(level, UInteractEvent.Kind.USE_ENTITY, player, hand, null, -1, entity, null, false));
        });
        Versioned.levels((level, loading) -> {
            if (UEvents.heard(ULevelEvent.class)) UEvents.post(new ULevelEvent((ULevel) (Object) level, loading));
        });
    }

    private static UInteractEvent post(Level level, UInteractEvent.Kind kind, Player player, InteractionHand hand, BlockPos pos, int face,
            Entity target, Vec3 hit, boolean inside) {
        return UEvents.post(new UInteractEvent((ULevel) (Object) level, kind, (UPlayer) (Object) player, hand == InteractionHand.OFF_HAND,
                pos == null ? null : (UPos) (Object) pos.immutable(), face, (UEntity) (Object) target,
                hit == null ? 0 : hit.x, hit == null ? 0 : hit.y, hit == null ? 0 : hit.z, inside));
    }

    private static InteractionResult result(UInteractEvent event) {
        if (event == null || !event.cancelled()) return InteractionResult.PASS;
        // PASS would let the game go on, so a cancelled click never answers it.
        return switch (event.result()) {
            case SUCCESS -> InteractionResult.SUCCESS;
            case CONSUME -> InteractionResult.CONSUME;
            case PASS, FAIL -> InteractionResult.FAIL;
        };
    }
}

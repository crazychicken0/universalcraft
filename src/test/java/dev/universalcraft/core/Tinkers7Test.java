package dev.universalcraft.core;

import dev.universalcraft.shim.T7Explosions;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.Event;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** tinkers7's Forge events and explosion helpers, without a running game. */
class Tinkers7Test {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        MinecraftForge.EVENT_BUS.start();
    }

    @Test
    void cancellingAProjectileImpactStopsItWithoutDamage() {
        ProjectileImpactEvent event = new ProjectileImpactEvent(null, null) {
        };
        assertEquals(ProjectileImpactEvent.ImpactResult.DEFAULT, event.getImpactResult());
        event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        assertFalse(event.isCanceled());
        event.setCanceled(true);
        assertEquals(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE, event.getImpactResult());
        ProjectileImpactEvent other = new ProjectileImpactEvent(null, null);
        other.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
        assertTrue(other.isCanceled());
    }

    @Test
    void cancellingRightClickBlockDeniesBlockAndItem() {
        assertTrue(new PlayerInteractEvent.RightClickBlock(null, null, BlockPos.ZERO, new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.ZERO, net.minecraft.core.Direction.UP, BlockPos.ZERO, false)) {
            @Override
            public net.minecraft.world.entity.player.Player getEntity() {
                return null;
            }
        }.isCancelable());
        PlayerInteractEvent.LeftClickBlock left = new PlayerInteractEvent.LeftClickBlock(null, BlockPos.ZERO, net.minecraft.core.Direction.UP,
                PlayerInteractEvent.LeftClickBlock.Action.convert(net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK));
        assertEquals(PlayerInteractEvent.LeftClickBlock.Action.STOP, left.getAction());
        left.setCanceled(true);
        assertEquals(Event.Result.DENY, left.getUseBlock());
        assertEquals(Event.Result.DENY, left.getUseItem());
    }

    @Test
    void arrowLooseCarriesTheChargeListenersSet() {
        ArrowLooseEvent event = new ArrowLooseEvent(null, new ItemStack(Items.BOW), null, 7, true);
        assertTrue(event.isCancelable());
        event.setCharge(20);
        assertEquals(20, event.getCharge());
    }

    @Test
    void detonateHandsAnOldExplosionsBlocksToListeners() {
        List<BlockPos> blocks = new ArrayList<>(List.of(BlockPos.ZERO));
        T7Explosions.Old old = (T7Explosions.Old) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {T7Explosions.Old.class},
                (proxy, method, args) -> method.getName().equals("universalcraft$toBlow") ? new it.unimi.dsi.fastutil.objects.ObjectArrayList<>(blocks) : null);
        ExplosionEvent.Detonate event = new ExplosionEvent.Detonate(null, old, new ArrayList<>());
        assertEquals(blocks, event.getAffectedBlocks());
        List<BlockPos> own = new ArrayList<>();
        assertSame(own, new ExplosionEvent.Detonate(null, old, new ArrayList<>(), own).getAffectedBlocks());
        assertTrue(new ExplosionEvent.Start(null, old).isCancelable());
        assertFalse(event.isCancelable());
    }
}

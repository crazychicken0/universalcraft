package dev.universalcraft.neo;

import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BrushableBlockRenderer;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.ConduitRenderer;
import net.minecraft.client.renderer.blockentity.DecoratedPotRenderer;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.client.renderer.blockentity.HangingSignRenderer;
import net.minecraft.client.renderer.blockentity.LecternRenderer;
import net.minecraft.client.renderer.blockentity.PistonHeadRenderer;
import net.minecraft.client.renderer.blockentity.ShulkerBoxRenderer;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.blockentity.SpawnerRenderer;
import net.minecraft.client.renderer.blockentity.TheEndGatewayRenderer;
import net.minecraft.client.renderer.blockentity.TrialSpawnerRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

import java.util.Set;

/** Client-side behaviour of NeoForge's additions to game classes. */
public final class NeoClientHooks {
    /** Renderers that NeoForge gives a box reaching beyond the world, as it does: their drawing has no fixed bounds. */
    private static final Set<Class<?>> UNBOUNDED = Set.of(BeaconRenderer.class, PistonHeadRenderer.class, TheEndGatewayRenderer.class);
    /** Renderers that NeoForge gives a box somewhat larger than the block. Here they get the block and its neighbours. */
    private static final Set<Class<?>> LARGER = Set.of(BannerRenderer.class, ChestRenderer.class, ConduitRenderer.class, DecoratedPotRenderer.class,
            EnchantTableRenderer.class, ShulkerBoxRenderer.class, SignRenderer.class, HangingSignRenderer.class, SkullBlockRenderer.class, SpawnerRenderer.class,
            TrialSpawnerRenderer.class, BrushableBlockRenderer.class, LecternRenderer.class);

    private static final AABB EVERYWHERE = new AABB(Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY,
            Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);

    private NeoClientHooks() {
    }

    public static AABB renderBox(Object renderer, BlockEntity blockEntity) {
        BlockPos pos = blockEntity.getBlockPos();
        if (UNBOUNDED.contains(renderer.getClass())) return EVERYWHERE;
        if (LARGER.contains(renderer.getClass())) return new AABB(pos).inflate(1);
        return new AABB(pos);
    }
}

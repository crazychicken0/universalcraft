// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraftforge.eventbus.api.Event;
import org.joml.Matrix4f;

/**
 * Forge's RenderLevelStageEvent (area client30), posted on the game bus by Client30LevelStageMixin at the one stage
 * that has a faithful place in the 1.21.10 frame: AFTER_TRIPWIRE_BLOCKS, right after the game draws the tripwire chunk
 * layer, as Forge posted it right after drawing the same layer. Drawing then still goes straight to the screen, as it
 * did, so listeners draw into the game's buffers and end their batches as before. The pose stack is identity: since
 * 1.21 the camera's rotation is part of the model-view matrix the game draws with, where Forge's pose stack held it;
 * positions remain relative to the camera, as listeners write them. Forge's other stages have no such place and are
 * left out, so mods that name them stay reported.
 */
public class RenderLevelStageEvent extends Event {
    private final Stage stage;
    private final LevelRenderer levelRenderer;
    private final PoseStack poseStack;
    private final Matrix4f projectionMatrix;
    private final int renderTick;
    private final float partialTick;
    private final Camera camera;
    private final Frustum frustum;

    public RenderLevelStageEvent(Stage stage, LevelRenderer levelRenderer, PoseStack poseStack, Matrix4f projectionMatrix, int renderTick,
            float partialTick, Camera camera, Frustum frustum) {
        this.stage = stage;
        this.levelRenderer = levelRenderer;
        this.poseStack = poseStack;
        this.projectionMatrix = projectionMatrix;
        this.renderTick = renderTick;
        this.partialTick = partialTick;
        this.camera = camera;
        this.frustum = frustum;
    }

    public Stage getStage() {
        return stage;
    }

    public LevelRenderer getLevelRenderer() {
        return levelRenderer;
    }

    public PoseStack getPoseStack() {
        return poseStack;
    }

    public Matrix4f getProjectionMatrix() {
        return projectionMatrix;
    }

    public int getRenderTick() {
        return renderTick;
    }

    public float getPartialTick() {
        return partialTick;
    }

    public Camera getCamera() {
        return camera;
    }

    public Frustum getFrustum() {
        return frustum;
    }

    /** The stages that are posted: only AFTER_TRIPWIRE_BLOCKS. */
    public static class Stage {
        public static final Stage AFTER_TRIPWIRE_BLOCKS = new Stage("after_tripwire_blocks");

        private final String name;

        private Stage(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}

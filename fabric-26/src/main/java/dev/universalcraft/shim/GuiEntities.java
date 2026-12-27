package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Entities drawn in a GUI as mods made for 1.20.1 asked (26.4 copy: the extractor takes the entity's render state, made here as 1.21.10's InventoryScreen made it).
 *
 * <p>1.20.1 drew at once, the entity's feet at (x, y), {@code scale} pixels to a block, turned by {@code pose}. Since
 * 1.20.2 the entity is drawn into a box, its origin at the box's centre, moved by a translation. So the box here is
 * centred on (x, y) with no translation, and large enough to hold the entity standing on its centre.
 */
public final class GuiEntities {
    private GuiEntities() {}

    /** Half the side of a box that holds the entity standing on its centre. */
    static int reach(LivingEntity e, int scale) {
        return (int) Math.ceil((Math.max(e.getBbHeight(), e.getBbWidth()) + 0.5F) * Math.abs(scale)) + 1;
    }

    /** InventoryScreen.renderEntityInInventory(graphics, x, y, scale, pose, cameraOrientation, entity) of 1.20.1. */
    public static void entity(GuiGraphicsExtractor g, int x, int y, int scale, Quaternionf pose, Quaternionf cameraOrientation, LivingEntity e) {
        int r = reach(e, scale);
        EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e).createRenderState(e, 1.0F);
        state.lightCoords = 15728880;
        state.shadowPieces.clear();
        state.outlineColor = 0;
        g.entity(state, scale, new Vector3f(), pose, cameraOrientation, x - r, y - r, x + r, y + r);
    }

    /**
     * InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x, y, scale, mouseX, mouseY, entity) of 1.20.1, where
     * mouseX and mouseY were offsets from the point the entity looks out from: it faces them, turned as 1.20.1 turned it.
     */
    public static void followsMouse(GuiGraphicsExtractor g, int x, int y, int scale, float mouseX, float mouseY, LivingEntity e) {
        // How far the mouse is from the eyes, as an angle that levels off at a quarter turn.
        float aside = (float) Math.atan(mouseX / 40.0F), above = (float) Math.atan(mouseY / 40.0F);
        float lean = above * 20.0F;
        Quaternionf tilt = new Quaternionf().rotateX((float) Math.toRadians(lean));
        Quaternionf upright = new Quaternionf().rotateZ((float) Math.PI).mul(tilt); // entities are drawn head down
        Facing before = Facing.of(e);
        float head = 180.0F + aside * 40.0F;
        new Facing(180.0F + aside * 20.0F, head, -lean, head, head).turn(e);
        try {
            entity(g, x, y, scale, upright, tilt, e);
        } finally {
            before.turn(e);
        }
    }

    /** Which way an entity's body and head point. */
    private record Facing(float body, float yaw, float pitch, float head, float headBefore) {
        static Facing of(LivingEntity e) {
            return new Facing(e.yBodyRot, e.getYRot(), e.getXRot(), e.yHeadRot, e.yHeadRotO);
        }

        void turn(LivingEntity e) {
            e.yBodyRot = body;
            e.setYRot(yaw);
            e.setXRot(pitch);
            e.yHeadRot = head;
            e.yHeadRotO = headBefore;
        }
    }
    /** SmithingScreen.ARMOR_STAND_ANGLE, a Quaternionfc on 26.4: the same turn, as a Quaternionf of the mod's own. */
    public static Quaternionf armorStandAngle() {
        return new Quaternionf().rotationXYZ(0.43633232F, 0.0F, (float) Math.PI);
    }
}

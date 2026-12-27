package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.InteractionHand;

/** tinkers40 (26.4): members of models and of the hand in first person that 1.20.1 armour and tool code used. */
public final class T40Client26 {
    private T40Client26() { }

    /** HumanoidModel.crouching: of the figure being drawn (V38Armor). */
    public static boolean crouching(HumanoidModel<?> model) {
        var state = V38Armor.drawing();
        return state != null && state.isCrouching;
    }

    /** HumanoidModel.young. */
    public static boolean young(HumanoidModel<?> model) {
        var state = V38Armor.drawing();
        return state != null && state.isBaby;
    }

    /** copyPropertiesTo copied the pose flags from model to model; each model reads them from the render state now. */
    public static void copyProperties(EntityModel<?> from, EntityModel<?> to) {
    }

    public static FirstPersonHandsAndItemsRenderer handsRenderer(GameRenderer renderer) {
        return renderer.firstPersonHandsAndItemsRenderer;
    }

    public static void itemUsed(FirstPersonHandsAndItemsRenderer renderer, InteractionHand hand) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.itemUsed(hand);
    }
}

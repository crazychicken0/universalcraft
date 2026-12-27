package net.minecraftforge.client.extensions.common;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.client.c32.C32ClientHooks;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Forge's client item extensions. Items supply their own through Item.initializeClient, which UniversalCraft adds to
 * Item and asks once (client32: C32ItemMixin); items that give none have the defaults, which are Forge's own. Asked by
 * the game here: the font for an item's text (GUI), applyForgeHandTransform (first person item, C32HandTransformMixin)
 * and getArmPose (player model, C32ArmPoseMixin). Not here, so not asked: Forge's custom item renderer, armor models,
 * and the rest.
 */
public interface IClientItemExtensions {
    IClientItemExtensions DEFAULT = new IClientItemExtensions() { };

    static IClientItemExtensions of(ItemStack stack) {
        return of(stack.getItem());
    }

    static IClientItemExtensions of(Item item) {
        return C32ClientHooks.extensions(item);
    }

    default Font getFont(ItemStack stack, FontContext context) {
        return null;
    }

    /** The model worn armour is drawn with; null keeps the game's. */
    default HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot,
                                                   HumanoidModel<?> original) {
        return null;
    }

    /** As {@link #getHumanoidArmorModel}, for a model of any shape; {@code original} keeps the game's. */
    default net.minecraft.client.model.Model getGenericArmorModel(LivingEntity entity, ItemStack stack,
                                                                  net.minecraft.world.entity.EquipmentSlot slot, HumanoidModel<?> original) {
        HumanoidModel<?> model = getHumanoidArmorModel(entity, stack, slot, original);
        return model != null ? model : original;
    }

    /** The arm pose for a player holding the stack, or null for the game's. */
    default HumanoidModel.ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
        return null;
    }

    /** Places the first person item; true if it did, so the game's own transforms are skipped. */
    default boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm, ItemStack itemInHand, float partialTick, float equipProcess, float swingProcess) {
        return false;
    }

    enum FontContext {
        ITEM_COUNT,
        TOOLTIP,
        SELECTED_ITEM_NAME
    }
}

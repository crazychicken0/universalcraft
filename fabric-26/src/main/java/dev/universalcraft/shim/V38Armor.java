package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.universalcraft.client.c32.C32ClientHooks;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * Forge's armour models on 26.4: an item whose client extensions give their own model is drawn with it while the layer
 * submits, into buffers of its own. The game's model of the slot is posed first, as such models copy its pose or draw it.
 */
public final class V38Armor {
    private V38Armor() {
    }

    private static final Map<Class<?>, Boolean> OVERRIDES = new HashMap<>();

    /** Whether the item's extensions override one of the armour model methods. */
    public static boolean custom(ItemStack stack) {
        if (stack.isEmpty()) return false;
        IClientItemExtensions extensions = C32ClientHooks.extensions(stack.getItem());
        return extensions != IClientItemExtensions.DEFAULT && OVERRIDES.computeIfAbsent(extensions.getClass(), type -> {
            for (Method m : type.getMethods()) {
                if ((m.getName().equals("getGenericArmorModel") || m.getName().equals("getHumanoidArmorModel"))
                        && m.getDeclaringClass() != IClientItemExtensions.class) return true;
            }
            return false;
        });
    }

    public static EquipmentSlot slot(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return equippable == null ? null : equippable.slot();
    }

    /** tinkers40: the state of the figure whose armour is being drawn, for mods that ask the model (T40Client26). */
    private static HumanoidRenderState drawing;

    public static HumanoidRenderState drawing() {
        return drawing;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean draw(PoseStack pose, SubmitNodeCollector collector, ItemStack stack, EquipmentSlot slot, int light,
                               HumanoidRenderState state, HumanoidModel<?> original) {
        if (slot(stack) != slot || !(ClientRenderStates.entity(state) instanceof LivingEntity entity)) return false;
        // tinkers40: the mod draws on its own copy of the pose stack: if it fails halfway, what it pushed does not stay
        // on the game's stack (which ends the game).
        PoseStack own = new PoseStack();
        own.last().set(pose.last());
        HumanoidRenderState before = drawing;
        drawing = state;
        try {
            Model model = C32ClientHooks.extensions(stack.getItem()).getGenericArmorModel(entity, stack, slot, original);
            if (model == null || model == original) return false;
            ((Model) original).setupAnim(state);
            RenderCapture buffers = new RenderCapture(collector);
            Identifier texture = texture(stack, entity, slot);
            VertexConsumer consumer = texture == null ? null : buffers.getBuffer(RenderTypes.armorCutoutNoCull(texture));
            if (model instanceof ClientOldDrawn old) {
                old.renderToBuffer(own, consumer, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            } else {
                if (consumer == null) return false;
                model.renderToBuffer(own, consumer, light, OverlayTexture.NO_OVERLAY, -1);
            }
            buffers.submit();
            return true;
        } catch (Throwable e) {
            if (e instanceof OutOfMemoryError error) throw error;
            C27Render.once("armor:" + stack.getItem(), "the armour model of " + stack.getItem() + " can not be drawn: " + e);
            LoggerFactory.getLogger("UniversalCraft").debug("armour model", e);
            return false;
        } finally {
            drawing = before;
        }
    }

    /** IForgeItem.getArmorTexture(stack, entity, slot, type), if the item declares one. */
    private static Identifier texture(ItemStack stack, Entity entity, EquipmentSlot slot) throws ReflectiveOperationException {
        for (Method m : stack.getItem().getClass().getMethods()) {
            if (m.getName().equals("getArmorTexture") && m.getParameterCount() == 4 && m.getReturnType() == String.class) {
                String name = (String) m.invoke(stack.getItem(), stack, entity, slot, null);
                return name == null ? null : Identifier.parse(name);
            }
        }
        return null;
    }
}

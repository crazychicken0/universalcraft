package dev.universalcraft.models;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.Client29CaptureSource;
import dev.universalcraft.shim.Client29Level;
import dev.universalcraft.shim.LegacyItemRenderer;
import dev.universalcraft.shim.ModelsBlockModel;
import dev.universalcraft.shim.RenderCapture;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * An item of a NeoForge mod whose model is "builtin/entity": the mod's own renderer draws it, placed by the model's
 * display transform as 1.21.1's item renderer placed it. A renderer that fails leaves the item to its plain model.
 */
public final class NeoItemModel26 implements ItemModel, SpecialModelRenderer<NeoItemModel26.Drawn> {
    /** One drawing of the item. */
    public record Drawn(ItemStack stack, ItemDisplayContext context) {}

    private static final Set<Item> BROKEN = ConcurrentHashMap.newKeySet();
    private final Identifier model;
    private final ItemModel fallback;
    private final Matrix4fc transformation;

    NeoItemModel26(Identifier model, ItemModel fallback, Matrix4fc transformation) {
        this.model = model;
        this.fallback = fallback;
        this.transformation = transformation;
    }

    private static LegacyItemRenderer renderer(Item item) {
        return IClientItemExtensions.of(item).getCustomRenderer();
    }

    @Override
    public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context, ClientLevel level,
                       ItemOwner owner, int seed) {
        if (BROKEN.contains(stack.getItem()) || renderer(stack.getItem()) == null) {
            fallback.update(state, stack, resolver, context, level, owner, seed);
            return;
        }
        PoseStack pose = new PoseStack();
        if (ModelsLegacyModels.resolved(model) instanceof ModelsBlockModel block) {
            ItemTransforms transforms = block.getTransforms();
            transforms.getTransform(context).apply(context.leftHand(), pose.last());
            pose.translate(0.5F, 0.5F, 0.5F);
        }
        Matrix4f local = new Matrix4f().translation(0.5F, 0.5F, 0.5F).mul(pose.last().pose()).translate(-0.5F, -0.5F, -0.5F).mul(transformation);
        // The mod's renderer may animate, so what the game keeps of a drawn item must not stand for the next frame.
        state.appendModelIdentityElement(new Object());
        state.setAnimated();
        ItemStackRenderState.LayerRenderState layer = state.newLayer();
        layer.setItemTransform(ItemTransform.NO_TRANSFORM);
        layer.setLocalTransform(local);
        layer.setUsesBlockLight(true);
        layer.setupSpecialModel(this, new Drawn(stack.copy(), context));
    }

    @Override
    public void submit(Drawn drawn, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        Item item = drawn.stack().getItem();
        if (BROKEN.contains(item)) return;
        RenderCapture capture = new RenderCapture(collector);
        // What the renderer writes into the buffers it is given, or into the game's "current" ones, goes to this frame.
        Client29CaptureSource buffers = new Client29CaptureSource(capture);
        Client29CaptureSource was = Client29Level.drawing(buffers);
        try {
            renderer(item).renderByItem(drawn.stack(), drawn.context(), dev.universalcraft.shim.S33Guard.copy(pose), buffers, light, overlay);
            capture.submit();
        } catch (RuntimeException | LinkageError e) {
            BROKEN.add(item);
            LoggerFactory.getLogger("UniversalCraft").error("UniversalCraft: the item renderer of {} failed; its plain model is drawn", item, e);
        } finally {
            Client29Level.drawing(was);
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> out) {
        for (int corner = 0; corner < 8; corner++) out.accept(new Vector3f(corner & 1, corner >> 1 & 1, corner >> 2 & 1));
    }

    @Override
    public Drawn extractArgument(ItemStack stack) {
        return new Drawn(stack, ItemDisplayContext.NONE);
    }
}

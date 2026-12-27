package net.minecraftforge.client.model.geometry;

import com.mojang.math.Transformation;
import dev.universalcraft.models.ModelsRenderTypes;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.RenderTypeGroup;

/** Forge's view of the model a geometry is baked for: its textures, lighting, transforms and render types. */
public interface IGeometryBakingContext {
    String getModelName();

    boolean hasMaterial(String name);

    SpriteId getMaterial(String name);

    boolean isGui3d();

    boolean useBlockLight();

    boolean useAmbientOcclusion();

    ItemTransforms getTransforms();

    Transformation getRootTransform();

    Identifier getRenderTypeHint();

    boolean isComponentVisible(String component, boolean fallback);

    /** The render types a name in "render_type" stands for. */
    default RenderTypeGroup getRenderType(Identifier name) {
        return ModelsRenderTypes.named(name);
    }
}

package dev.universalcraft.shim;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Model as it was before 1.21.2, for mod classes that extended it directly (rule "extend" in client30.rules): made from
 * its render type function alone, and drawing itself in renderToBuffer (see {@link ClientOldDrawn}). Since 1.21.2 a
 * model is made from its root part, which the game draws; an old model has no root of its own, so it gets an empty
 * one, which nothing draws because renderToBuffer goes to the old method. renderType(location) is the game's, from the
 * same function.
 */
public abstract class ClientOldModel extends Model<Object> implements ClientOldDrawn {
    protected ClientOldModel(Function<ResourceLocation, RenderType> renderType) {
        super(new ModelPart(List.of(), Map.of()), renderType);
    }
}

package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * The superclass of a mod's render type class (extend rule in client27-26.rules). Old mods extended RenderType only to
 * reach its shards and its create methods; 26.4's RenderType cannot be extended. An instance of such a class is not a
 * render type: the render types it makes are the game's own ({@link C27Render}).
 */
public class C27RenderTypeBase extends C27Shard {
    public C27RenderTypeBase(String name, VertexFormat format, PrimitiveTopology mode, int bufferSize, boolean crumbling,
                             boolean sort, Runnable setup, Runnable clear) {
        super(name, setup, clear);
    }

    public static RenderType create(String name, VertexFormat format, PrimitiveTopology mode, int bufferSize,
                                    boolean crumbling, boolean sort, C27Shard.CompositeState state) {
        return C27Render.create(name, format, mode, bufferSize, crumbling, sort, state);
    }
}

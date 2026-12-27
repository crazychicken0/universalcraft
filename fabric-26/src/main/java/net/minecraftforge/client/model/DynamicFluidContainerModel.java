package net.minecraftforge.client.model;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraftforge.client.RenderTypeGroup;

/**
 * Forge's bucket model. Only its render types are here, which mods use for fluid layers of their own models; the model
 * itself ("forge:fluid_container") is not provided.
 */
public final class DynamicFluidContainerModel {
    private DynamicFluidContainerModel() {}

    /**
     * Translucent in the world and in item form. Forge drew the unlit variant without light; 26.4's item sheets have no
     * unlit translucent type, so both draw lit.
     */
    public static RenderTypeGroup getLayerRenderTypes(boolean unlit) {
        return new RenderTypeGroup(RenderTypes.translucentMovingBlock(), Sheets.translucentItemSheet());
    }
}

package dev.universalcraft.shim;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.function.Supplier;

/**
 * Forge's ForgeRenderTypes on 26.4, as far as model code uses it (rule in models26.rules): the item types its models
 * name. Each maps to the 26.4 item sheet that draws the same way; Forge's unsorted translucent type has no 26.4 twin, so
 * it takes the sorted one.
 */
public enum ModelsForgeRenderTypes {
    ITEM_LAYERED_SOLID(Sheets::cutoutItemSheet),
    ITEM_LAYERED_CUTOUT(Sheets::cutoutItemSheet),
    ITEM_LAYERED_CUTOUT_MIPPED(Sheets::cutoutItemSheet),
    ITEM_LAYERED_TRANSLUCENT(Sheets::translucentItemSheet),
    ITEM_UNSORTED_TRANSLUCENT(Sheets::translucentItemSheet),
    ITEM_UNLIT_TRANSLUCENT(Sheets::translucentItemSheet),
    ITEM_UNSORTED_UNLIT_TRANSLUCENT(Sheets::translucentItemSheet);

    private final Supplier<RenderType> type;

    ModelsForgeRenderTypes(Supplier<RenderType> type) {
        this.type = type;
    }

    public RenderType get() {
        return type.get();
    }
}

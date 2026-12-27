// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.client;

import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Forge's pair of render types a model draws in: one for the world, one for items (and one for items on "fabulous"
 * graphics). On 26.4 the world types are those of moving blocks (RenderTypes.solidMovingBlock and so on), which name the
 * chunk layer; see {@link dev.universalcraft.models.ModelsRenderTypes}.
 */
public record RenderTypeGroup(RenderType block, RenderType entity, RenderType entityFabulous) {
    public static final RenderTypeGroup EMPTY = new RenderTypeGroup(null, null, null);

    public RenderTypeGroup {
        if ((block == null) != (entity == null) || (entity == null) != (entityFabulous == null)) {
            throw new IllegalArgumentException("The render types in a group must either be all null, or all non-null.");
        }
    }

    public RenderTypeGroup(RenderType block, RenderType entity) {
        this(block, entity, entity);
    }

    public boolean isEmpty() {
        return block == null;
    }
}

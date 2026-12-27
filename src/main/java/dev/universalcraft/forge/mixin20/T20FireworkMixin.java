package dev.universalcraft.forge.mixin20;

import net.minecraft.world.item.crafting.FireworkStarRecipe;
import org.spongepowered.asm.mixin.Mixin;

/** 1.21.10 still has FireworkStarRecipe.SHAPE_BY_ITEM; fabric-26 has the hook under this name. */
@Mixin(FireworkStarRecipe.class)
public class T20FireworkMixin {
}

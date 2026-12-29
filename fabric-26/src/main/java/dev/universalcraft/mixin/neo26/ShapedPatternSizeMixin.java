package dev.universalcraft.mixin.neo26;

import dev.universalcraft.shim.NeoCraftingSize;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** The pattern codec's size check: its first 3 is the number of rows, its second the length of a row. */
@Mixin(targets = "net.minecraft.world.item.crafting.ShapedRecipePattern$Data")
public class ShapedPatternSizeMixin {
    @ModifyConstant(method = "lambda$static$0", constant = @Constant(intValue = 3, ordinal = 0))
    private static int universalcraft$rows(int vanilla) {
        return NeoCraftingSize.height();
    }

    @ModifyConstant(method = "lambda$static$0", constant = @Constant(intValue = 3, ordinal = 1))
    private static int universalcraft$columns(int vanilla) {
        return NeoCraftingSize.width();
    }
}

package dev.universalcraft.visual37.mixin;

import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.Mixin;

/**
 * SignBlockEntity.createDefaultSignText() of 1.20 (26.4 starts with SignText.EMPTY), which a mod's sign calls in its
 * constructor: without it the sign's block entity can not be made. A mod that overrode it is not asked any more.
 */
@Mixin(SignBlockEntity.class)
public abstract class V37SignTextMixin {
    public SignText createDefaultSignText() {
        return SignText.EMPTY;
    }
}
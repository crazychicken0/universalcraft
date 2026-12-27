package dev.universalcraft.forge.mixin41;

import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.Mixin;

/**
 * SignBlockEntity.createDefaultSignText, gone in 26.4: a 1.20.1 sign block entity calls it for the text it recolours
 * (white on a dark board). The default is the empty text, as the game's constructor now takes it.
 */
@Mixin(SignBlockEntity.class)
abstract class D41SignMixin {
    public SignText createDefaultSignText() {
        return SignText.EMPTY;
    }
}
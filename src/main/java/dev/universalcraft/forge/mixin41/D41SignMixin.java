package dev.universalcraft.forge.mixin41;

import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Nothing on 1.21.10, which still has SignBlockEntity.createDefaultSignText. The copy for 26.4 adds it. */
@Mixin(SignBlockEntity.class)
abstract class D41SignMixin {
}
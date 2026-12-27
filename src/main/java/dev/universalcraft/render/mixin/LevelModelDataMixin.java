package dev.universalcraft.render.mixin;

import dev.universalcraft.render.ext.NeoLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Level.class)
abstract class LevelModelDataMixin implements NeoLevel {
}
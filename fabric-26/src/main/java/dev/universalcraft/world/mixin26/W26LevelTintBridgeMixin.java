package dev.universalcraft.world.mixin26;

import net.minecraft.world.level.Level;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Implements;
import org.spongepowered.asm.mixin.Interface;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.21.1 exposed BlockAndTintGetter as a common Level interface. In 26.4 its server-safe stand-in is supplied before
 * mixins load; attach that marker to Level so old common code can still pass ServerLevel to methods using the type.
 * On a dedicated server, the class name resolves to the empty server-safe stand-in, not the absent client class.
 */
@Mixin(Level.class)
@Implements(@Interface(iface = BlockAndTintGetter.class, prefix = "uc$"))
public abstract class W26LevelTintBridgeMixin { }

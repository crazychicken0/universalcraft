package dev.universalcraft.forge.mixin23;

import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.Bogged;
import net.minecraftforge.common.IForgeShearable;
import org.spongepowered.asm.mixin.Mixin;

/** tinkers23: the mobs Forge makes IForgeShearable, for mods that look for shearable things by that interface. */
@Mixin({Sheep.class, MushroomCow.class, SnowGolem.class, Bogged.class})
public abstract class T23ShearableMixin implements IForgeShearable {
}
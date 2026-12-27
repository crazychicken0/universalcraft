package net.minecraftforge.common;

import dev.universalcraft.forge.T13ForgeAttributes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.registries.RegistryObject;

/**
 * tinkers13: Forge's own registry objects that mods read. Forge 1.20.1's attributes, by their Forge ids:
 * <ul>
 * <li>forge:entity_reach, forge:block_reach and forge:entity_gravity are the game's entity_interaction_range,
 *     block_interaction_range and gravity (the attributes NeoForge itself moved to in 1.20.5); their Forge ids are
 *     aliases of the game's entries (T13ForgeAttributes), so data naming them finds them too.</li>
 * <li>forge:swim_speed and forge:step_height_addition have no game counterpart; they are registered as Forge did and
 *     act where Forge applied them (dev.universalcraft.forge.mixin13.T13SwimMixin, T13StepMixin).</li>
 * </ul>
 * tinkers15: the milk fluid (enableMilkFluid, MILK_TYPE, MILK, FLOWING_MILK; dev.universalcraft.forge.T15Milk) and the
 * forge:none biome modifier codec (NONE_BIOME_MODIFIER_TYPE, dev.universalcraft.forge.ForgeBiomes).
 * Not here, so still reported where mods use them: NAMETAG_DISTANCE (client rendering) and Forge's other biome
 * modifier and structure modifier codecs.
 */
public final class ForgeMod {
    public static final RegistryObject<Attribute> SWIM_SPEED = attribute(T13ForgeAttributes.SWIM_SPEED_ID);
    public static final RegistryObject<Attribute> ENTITY_GRAVITY = attribute("entity_gravity");
    public static final RegistryObject<Attribute> BLOCK_REACH = attribute("block_reach");
    public static final RegistryObject<Attribute> ENTITY_REACH = attribute("entity_reach");
    public static final RegistryObject<Attribute> STEP_HEIGHT_ADDITION = attribute(T13ForgeAttributes.STEP_HEIGHT_ID);

    public static final RegistryObject<net.minecraftforge.fluids.FluidType> MILK_TYPE = RegistryObject.createOptional(
            dev.universalcraft.forge.T15Milk.MILK, dev.universalcraft.forge.ForgeFluidTypes.KEY, "minecraft");
    public static final RegistryObject<net.minecraft.world.level.material.Fluid> MILK = RegistryObject.createOptional(
            dev.universalcraft.forge.T15Milk.MILK, Registries.FLUID, "minecraft");
    public static final RegistryObject<net.minecraft.world.level.material.Fluid> FLOWING_MILK = RegistryObject.createOptional(
            dev.universalcraft.forge.T15Milk.FLOWING_MILK, Registries.FLUID, "minecraft");
    public static final RegistryObject<com.mojang.serialization.Codec<? extends net.minecraftforge.common.world.BiomeModifier>> NONE_BIOME_MODIFIER_TYPE =
            noneBiomeModifier();

    private ForgeMod() { }

    /** Registers the milk fluid as Forge does, before the mods' fluids (dev.universalcraft.forge.T15Milk). */
    public static void enableMilkFluid() {
        dev.universalcraft.forge.T15Milk.enable();
    }

    private static RegistryObject<com.mojang.serialization.Codec<? extends net.minecraftforge.common.world.BiomeModifier>> noneBiomeModifier() {
        dev.universalcraft.forge.ForgeBiomes.serializers(); // listed among the registries, so the object finds it
        return RegistryObject.create(ResourceLocation.fromNamespaceAndPath("forge", "none"), dev.universalcraft.forge.ForgeBiomes.SERIALIZERS_KEY, "forge");
    }

    /** The entries themselves are registered by ForgeBootstrap, as Forge registers them before any mod's. */
    private static RegistryObject<Attribute> attribute(String path) {
        return RegistryObject.create(T13ForgeAttributes.id(path), Registries.ATTRIBUTE, "forge");
    }
}

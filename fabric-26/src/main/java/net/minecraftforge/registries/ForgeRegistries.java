package net.minecraftforge.registries;

import dev.universalcraft.forge.VanillaRegistry;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.StatType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.material.Fluid;

/**
 * Forge's names for the game's registries. Enchantments, biomes and paintings are data now rather than registry
 * entries, schedules are gone, features, carvers
 * and block state providers are registered as codecs, and Forge's own registries do not exist yet, so those fields are left out and their use is reported.
 */
public class ForgeRegistries {
    public static final IForgeRegistry<Block> BLOCKS = of(BuiltInRegistries.BLOCK);
    public static final IForgeRegistry<Fluid> FLUIDS = of(BuiltInRegistries.FLUID);
    public static final IForgeRegistry<Item> ITEMS = of(BuiltInRegistries.ITEM);
    public static final IForgeRegistry<MobEffect> MOB_EFFECTS = of(BuiltInRegistries.MOB_EFFECT);
    public static final IForgeRegistry<SoundEvent> SOUND_EVENTS = of(BuiltInRegistries.SOUND_EVENT);
    public static final IForgeRegistry<Potion> POTIONS = of(BuiltInRegistries.POTION);
    public static final IForgeRegistry<EntityType<?>> ENTITY_TYPES = of(BuiltInRegistries.ENTITY_TYPE);
    public static final IForgeRegistry<BlockEntityType<?>> BLOCK_ENTITY_TYPES = of(BuiltInRegistries.BLOCK_ENTITY_TYPE);
    public static final IForgeRegistry<ParticleType<?>> PARTICLE_TYPES = of(BuiltInRegistries.PARTICLE_TYPE);
    public static final IForgeRegistry<MenuType<?>> MENU_TYPES = of(BuiltInRegistries.MENU);
    public static final IForgeRegistry<RecipeType<?>> RECIPE_TYPES = of(BuiltInRegistries.RECIPE_TYPE);
    public static final IForgeRegistry<RecipeSerializer<?>> RECIPE_SERIALIZERS = of(BuiltInRegistries.RECIPE_SERIALIZER);
    public static final IForgeRegistry<Attribute> ATTRIBUTES = of(BuiltInRegistries.ATTRIBUTE);
    public static final IForgeRegistry<StatType<?>> STAT_TYPES = of(BuiltInRegistries.STAT_TYPE);
    public static final IForgeRegistry<SerializableArgument.Type<?>> COMMAND_ARGUMENT_TYPES = of(BuiltInRegistries.COMMAND_ARGUMENT_TYPE);
    public static final IForgeRegistry<VillagerProfession> VILLAGER_PROFESSIONS = of(BuiltInRegistries.VILLAGER_PROFESSION);
    public static final IForgeRegistry<PoiType> POI_TYPES = of(BuiltInRegistries.POINT_OF_INTEREST_TYPE);
    public static final IForgeRegistry<MemoryModuleType<?>> MEMORY_MODULE_TYPES = of(BuiltInRegistries.MEMORY_MODULE_TYPE);
    public static final IForgeRegistry<SensorType<?>> SENSOR_TYPES = of(BuiltInRegistries.SENSOR_TYPE);
    public static final IForgeRegistry<Activity> ACTIVITIES = of(BuiltInRegistries.ACTIVITY);
    public static final IForgeRegistry<ChunkStatus> CHUNK_STATUS = of(BuiltInRegistries.CHUNK_STATUS);
    public static final IForgeRegistry<FoliagePlacerType<?>> FOLIAGE_PLACER_TYPES = of(BuiltInRegistries.FOLIAGE_PLACER_TYPE);
    public static final IForgeRegistry<TreeDecoratorType<?>> TREE_DECORATOR_TYPES = of(BuiltInRegistries.TREE_DECORATOR_TYPE);

    /** Forge's fluid type registry, as in the 1.21.10 copy of this class (fluids26). */
    public static final java.util.function.Supplier<IForgeRegistry<net.minecraftforge.fluids.FluidType>> FLUID_TYPES =
            () -> of(dev.universalcraft.forge.ForgeFluidTypes.registry());

    /** forge:global_loot_modifier_serializers (dev.universalcraft.forge.ForgeLoot), as in the 1.21.10 copy (mantle27). */
    public static final java.util.function.Supplier<IForgeRegistry<com.mojang.serialization.Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier>>>
            GLOBAL_LOOT_MODIFIER_SERIALIZERS = () -> of(dev.universalcraft.forge.ForgeLoot.registry());

    /** forge:biome_modifier_serializers, the codecs of biome modifier types (biomes26, dev.universalcraft.forge.ForgeBiomes). */
    public static final java.util.function.Supplier<IForgeRegistry<com.mojang.serialization.Codec<? extends net.minecraftforge.common.world.BiomeModifier>>>
            BIOME_MODIFIER_SERIALIZERS = () -> of(dev.universalcraft.forge.ForgeBiomes.serializers());

    /** tinkers21: forge:entity_data_serializers, as in the 1.21.10 copy (dev.universalcraft.forge.ForgeDataSerializers). */
    public static final java.util.function.Supplier<IForgeRegistry<net.minecraft.network.syncher.EntityDataSerializer<?>>> ENTITY_DATA_SERIALIZERS =
            () -> of(dev.universalcraft.forge.ForgeDataSerializers.registry());

    /** tinkers20: enchantments are data, so this is a view of the running game's registry. */
    public static final IForgeRegistry<net.minecraft.world.item.enchantment.Enchantment> ENCHANTMENTS =
            new dev.universalcraft.forge.T20Registry<>(net.minecraft.core.registries.Registries.ENCHANTMENT, () -> dev.universalcraft.shim.WorldRegistries.current()
                    .lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT));

    /** client27: biomes are data too. */
    public static final IForgeRegistry<net.minecraft.world.level.biome.Biome> BIOMES =
            new dev.universalcraft.forge.T20Registry<>(net.minecraft.core.registries.Registries.BIOME, () -> dev.universalcraft.shim.WorldRegistries.current()
                    .lookupOrThrow(net.minecraft.core.registries.Registries.BIOME));

    /** Paintings are data too. */
    public static final IForgeRegistry<net.minecraft.world.entity.decoration.painting.PaintingVariant> PAINTING_VARIANTS =
            new dev.universalcraft.forge.T20Registry<>(net.minecraft.core.registries.Registries.PAINTING_VARIANT, () -> dev.universalcraft.shim.WorldRegistries.current()
                    .lookupOrThrow(net.minecraft.core.registries.Registries.PAINTING_VARIANT));

    /** tinkers20: dev.universalcraft.forge.T20DisplayContexts. */
    public static final java.util.function.Supplier<IForgeRegistry<net.minecraft.world.item.ItemDisplayContext>> DISPLAY_CONTEXTS =
            () -> dev.universalcraft.forge.T20DisplayContexts.INSTANCE;

    public static final class Keys {
        /** client26start: the game's own registry keys, under Forge's names. */
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.level.block.Block>> BLOCKS =
                net.minecraft.core.registries.Registries.BLOCK;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.level.material.Fluid>> FLUIDS =
                net.minecraft.core.registries.Registries.FLUID;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.item.Item>> ITEMS =
                net.minecraft.core.registries.Registries.ITEM;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.effect.MobEffect>> MOB_EFFECTS =
                net.minecraft.core.registries.Registries.MOB_EFFECT;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.sounds.SoundEvent>> SOUND_EVENTS =
                net.minecraft.core.registries.Registries.SOUND_EVENT;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.item.alchemy.Potion>> POTIONS =
                net.minecraft.core.registries.Registries.POTION;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.item.enchantment.Enchantment>> ENCHANTMENTS =
                net.minecraft.core.registries.Registries.ENCHANTMENT;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.entity.EntityType<?>>> ENTITY_TYPES =
                net.minecraft.core.registries.Registries.ENTITY_TYPE;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.level.block.entity.BlockEntityType<?>>> BLOCK_ENTITY_TYPES =
                net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.core.particles.ParticleType<?>>> PARTICLE_TYPES =
                net.minecraft.core.registries.Registries.PARTICLE_TYPE;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.inventory.MenuType<?>>> MENU_TYPES =
                net.minecraft.core.registries.Registries.MENU;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.item.crafting.RecipeType<?>>> RECIPE_TYPES =
                net.minecraft.core.registries.Registries.RECIPE_TYPE;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.item.crafting.RecipeSerializer<?>>> RECIPE_SERIALIZERS =
                net.minecraft.core.registries.Registries.RECIPE_SERIALIZER;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.entity.ai.attributes.Attribute>> ATTRIBUTES =
                net.minecraft.core.registries.Registries.ATTRIBUTE;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.stats.StatType<?>>> STAT_TYPES =
                net.minecraft.core.registries.Registries.STAT_TYPE;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.entity.ai.village.poi.PoiType>> POI_TYPES =
                net.minecraft.core.registries.Registries.POINT_OF_INTEREST_TYPE;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.entity.decoration.painting.PaintingVariant>> PAINTING_VARIANTS =
                net.minecraft.core.registries.Registries.PAINTING_VARIANT;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.level.biome.Biome>> BIOMES =
                net.minecraft.core.registries.Registries.BIOME;
        /** tinkers18: never posted by a register event, so mods' registration into it does not run. */
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.world.item.ItemDisplayContext>> DISPLAY_CONTEXTS =
                net.minecraft.resources.ResourceKey.createRegistryKey(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("forge", "display_contexts"));
        /** tinkers21 */
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraft.network.syncher.EntityDataSerializer<?>>> ENTITY_DATA_SERIALIZERS =
                dev.universalcraft.forge.ForgeDataSerializers.KEY;
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraftforge.fluids.FluidType>> FLUID_TYPES =
                dev.universalcraft.forge.ForgeFluidTypes.KEY;
        /** mantle27: as in the 1.21.10 copy (dev.universalcraft.forge.ForgeLoot). */
        public static final net.minecraft.resources.ResourceKey<Registry<com.mojang.serialization.Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier>>>
                GLOBAL_LOOT_MODIFIER_SERIALIZERS = dev.universalcraft.forge.ForgeLoot.KEY;

        /** biomes26: the data registry of biome modifiers and that of their codecs (dev.universalcraft.forge.ForgeBiomes). */
        public static final net.minecraft.resources.ResourceKey<Registry<net.minecraftforge.common.world.BiomeModifier>> BIOME_MODIFIERS =
                dev.universalcraft.forge.ForgeBiomes.KEY;
        public static final net.minecraft.resources.ResourceKey<Registry<com.mojang.serialization.Codec<? extends net.minecraftforge.common.world.BiomeModifier>>>
                BIOME_MODIFIER_SERIALIZERS = dev.universalcraft.forge.ForgeBiomes.SERIALIZERS_KEY;

        private Keys() { }
    }

    private static <T> IForgeRegistry<T> of(Registry<T> registry) {
        return new VanillaRegistry<>(registry);
    }
}

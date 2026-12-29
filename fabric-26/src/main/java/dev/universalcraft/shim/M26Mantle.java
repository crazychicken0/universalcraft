package dev.universalcraft.shim;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.datafixers.types.Type;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * mantle26 (26.4): Mantle's server and common game calls that no longer link on 26.4 (rules in mantle26-26.rules).
 * Each method does what the 1.20.1 game (or Forge, where Forge added the member) did, in 26.4's terms.
 */
public final class M26Mantle {
    private M26Mantle() { }

    // Chunks

    /** ChunkAccess.setUnsaved(boolean) set the flag; 1.21.2 split it into markUnsaved and tryMarkSaved. */
    public static void setUnsaved(LevelChunk chunk, boolean unsaved) {
        chunkSetUnsaved(chunk, unsaved);
    }

    public static void chunkSetUnsaved(ChunkAccess chunk, boolean unsaved) {
        if (unsaved) chunk.markUnsaved();
        else chunk.tryMarkSaved();
    }

    // MobType (1.20.5 replaced it by the entity type tags undead, arthropod, illager and aquatic)

    private static final ClassValue<Method> MOB_TYPE_OVERRIDE = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != LivingEntity.class; c = c.getSuperclass()) {
                try {
                    Method m = c.getDeclaredMethod("getMobType");
                    if (m.getReturnType() == M26MobType.class) {
                        m.setAccessible(true);
                        return m;
                    }
                } catch (NoSuchMethodException e) {
                    // keep looking in the superclass
                }
            }
            return null;
        }
    };

    /**
     * LivingEntity.getMobType. An old mod's entity that overrides it (its override now returns M26MobType) is asked
     * itself, as the game asked it; any other entity gets the type its entity type's tags give, in the order the
     * tags replaced the old overrides (a drowned is undead, not water, as Zombie.getMobType said).
     */
    public static M26MobType mobType(LivingEntity entity) {
        Method own = MOB_TYPE_OVERRIDE.get(entity.getClass());
        if (own != null) {
            try {
                return (M26MobType) own.invoke(entity);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("getMobType of " + entity.getClass().getName(), e);
            }
        }
        Holder.Reference<EntityType<?>> type = entity.getType().builtInRegistryHolder();
        if (type.is(EntityTypeTags.UNDEAD)) return M26MobType.UNDEAD;
        if (type.is(EntityTypeTags.ARTHROPOD)) return M26MobType.ARTHROPOD;
        if (type.is(EntityTypeTags.ILLAGER)) return M26MobType.ILLAGER;
        if (type.is(EntityTypeTags.AQUATIC)) return M26MobType.WATER;
        return M26MobType.UNDEFINED;
    }

    // Tags and ids

    /** Forge's Holder.Reference.containsTag (IReverseTag): the holder is in the tag. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean containsTag(Holder.Reference holder, TagKey tag) {
        return holder.is(tag);
    }

    /** Forge's Holder.getTagKeys: the tags the holder is in, which the game calls tags(). */
    @SuppressWarnings("rawtypes")
    public static Stream tagKeys(Holder holder) {
        return holder.tags();
    }

    /** ResourceLocation.compareNamespaced, as 1.20.1 wrote it: namespace first, then path. */
    public static int compareNamespaced(Identifier a, Identifier b) {
        int c = a.getNamespace().compareTo(b.getNamespace());
        return c != 0 ? c : a.getPath().compareTo(b.getPath());
    }

    /** DamageSource.isIndirect: the causing entity is not the direct one, the negation of isDirect. */
    public static boolean isIndirect(DamageSource source) {
        return !source.isDirect();
    }

    // Server and commands

    /** MinecraftServer.getServerDirectory gave a File; it gives a Path now. */
    public static File serverDirectory(MinecraftServer server) {
        return server.getServerDirectory().toFile();
    }

    /** MinecraftServer.getFile(name): the file of that name in the server directory. */
    public static File serverFile(MinecraftServer server, String name) {
        return server.getServerDirectory().resolve(name).toFile();
    }

    /** CommandSourceStack.getRecipeManager: the server's recipe manager. */
    public static RecipeManager recipeManager(CommandSourceStack source) {
        return source.getServer().getRecipeManager();
    }

    /** CommandSourceStack.getRecipeNames: the ids of the server's recipes, for suggestions. */
    public static Stream<Identifier> recipeNames(CommandSourceStack source) {
        return source.getServer().getRecipeManager().getRecipes().stream().map(h -> h.id().identifier());
    }

    /** ResourceArgument.resource no longer takes the build context (registries are looked up when parsing). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ArgumentType<Holder.Reference<?>> resourceArgument(CommandBuildContext context, ResourceKey<? extends Registry<?>> registry) {
        return ResourceArgument.resource((ResourceKey) registry);
    }

    /** The overload without a margin used 0.3, as the game's own one did. */
    public static EntityHitResult entityHit(Level level, Entity entity, Vec3 from, Vec3 to, AABB box, Predicate<Entity> filter) {
        return ProjectileUtil.getEntityHitResult(level, entity, from, to, box, filter, 0.3F);
    }

    /** LecternBlock.tryPlaceBook took any (nullable) entity, for the game event; it takes a living one now. */
    public static boolean tryPlaceBook(Entity entity, Level level, BlockPos pos, BlockState state, ItemStack book) {
        return LecternBlock.tryPlaceBook(entity instanceof LivingEntity living ? living : null, level, pos, state, book);
    }

    // Registration

    /**
     * new BlockSetType(name): wood sounds, opened by hand, wind charges and arrows, pressed by everything. 26.4's
     * BlockSetType is a record without a name holding exactly those values in DEFAULT_WOOD.
     */
    public static BlockSetType blockSetType(String name) {
        return BlockSetType.DEFAULT_WOOD;
    }

    /**
     * BlockSetType.register and WoodType.register put the type in a list for lookups by name. 26.4 keeps no such
     * list (the records have no values() or registry), so the type is used as it is, as register returned it.
     */
    public static BlockSetType registerSetType(BlockSetType type) {
        return type;
    }

    public static WoodType registerWoodType(WoodType type) {
        return type;
    }

    /** PressurePlateBlock took its sensitivity separately; the set type carries it now. */
    public static BlockSetType plateType(BlockSetType type, BlockSetType.PressurePlateSensitivity sensitivity) {
        if (type.pressurePlateSensitivity() == sensitivity) return type;
        return new BlockSetType(type.canOpenByHand(), type.canOpenByWindCharge(), type.canButtonBeActivatedByArrows(),
                sensitivity, type.blockSoundSet(), type.doorClose(), type.doorOpen(), type.trapdoorClose(),
                type.trapdoorOpen(), type.pressurePlateClickOff(), type.pressurePlateClickOn(), type.buttonClickOff(),
                type.buttonClickOn());
    }

    /** Forge's StairBlock(Supplier, Properties): the base state is needed when the block is made now. */
    public static BlockState stairState(Supplier<BlockState> base) {
        return base.get();
    }

    /**
     * Forge's FlowerPotBlock(emptyPot, plant, properties) for a filled pot. With the game's empty pot it is the
     * game's FlowerPotBlock(plant, properties), whose constructor also lists the filled pot for the game's empty
     * pot, as Forge's emptyPot.addPlant did. Forge's own empty pots (emptyPot null, or another empty pot) have no
     * counterpart and are refused.
     */
    public static Block potContent(Supplier<? extends FlowerPotBlock> emptyPot, Supplier<? extends Block> plant) {
        if (emptyPot == null || emptyPot.get() != Blocks.FLOWER_POT)
            throw new UnsupportedOperationException("UniversalCraft: Forge flower pots other than the game's empty pot are not translated");
        return plant.get();
    }

    /**
     * Forge's addPlant on the game's empty pot. The filled pot's constructor (potContent) has already listed it,
     * so there is nothing left to do; any other empty pot is refused as in potContent.
     */
    public static void addPlant(FlowerPotBlock pot, Identifier plant, Supplier<? extends Block> filled) {
        if (pot != Blocks.FLOWER_POT)
            throw new UnsupportedOperationException("UniversalCraft: Forge flower pots other than the game's empty pot are not translated");
    }

    /** Forge's empty-pot accessor, which is the built-in flower pot in 26.4 too. */
    public static FlowerPotBlock emptyPot(FlowerPotBlock pot) {
        return (FlowerPotBlock) Blocks.FLOWER_POT;
    }

    /** Forge's view of filled pots, rebuilt from 26.4's registered FlowerPotBlocks. */
    public static Map<Identifier, Supplier<? extends Block>> fullPotsView(FlowerPotBlock emptyPot) {
        if (emptyPot != Blocks.FLOWER_POT)
            throw new UnsupportedOperationException("UniversalCraft: Forge flower pots other than the game's empty pot are not translated");
        Map<Identifier, Supplier<? extends Block>> pots = new LinkedHashMap<>();
        for (Block block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            if (!(block instanceof FlowerPotBlock filled) || filled == emptyPot) continue;
            Block plant = pottedBlock(filled);
            if (plant == Blocks.AIR) continue;
            Identifier id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(plant);
            pots.put(id, () -> filled);
        }
        return pots;
    }

    private static Block pottedBlock(FlowerPotBlock pot) {
        for (Field field : FlowerPotBlock.class.getDeclaredFields()) {
            if (field.getType() != Block.class) continue;
            try {
                field.setAccessible(true);
                Object value = field.get(pot);
                if (value instanceof Block block && block != Blocks.AIR && block != Blocks.FLOWER_POT) return block;
            } catch (ReflectiveOperationException | RuntimeException e) {
                throw new IllegalStateException("Cannot read a potted block from " + pot, e);
            }
        }
        return Blocks.AIR;
    }

    /** Properties.dropsLike(block): the block's loot table, which it knows once it is made. */
    public static BlockBehaviour.Properties dropsLike(BlockBehaviour.Properties properties, Block block) {
        return properties.overrideLootTable(block.getLootTable());
    }

    /** The data fixer type was only stored, never read (mods pass null). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static BlockEntityType blockEntityType(BlockEntityType.BlockEntitySupplier factory, Set blocks, Type<?> dataType) {
        return new BlockEntityType(factory, blocks);
    }

    /** EntityType.Builder.build(id) takes the registry key now, which also names the type's translation and loot. */
    @SuppressWarnings("rawtypes")
    public static EntityType buildEntityType(EntityType.Builder builder, String id) {
        return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.parse(id)));
    }

    /** SignItem was a StandingAndWallBlockItem attached downwards; the sign block opens the editor itself now. */
    public static Direction signDirection() {
        return Direction.DOWN;
    }
}

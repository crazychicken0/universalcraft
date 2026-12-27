package dev.universalcraft.shim;

import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import dev.universalcraft.world.mixin.TagInputAccess;
import dev.universalcraft.world.mixin.TagOutputAccess;
import com.mojang.serialization.Codec;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Saving and loading. Up to 1.21.5 everything read and wrote a CompoundTag; since then it is given a ValueInput or a
 * ValueOutput. Both wrap a tag, and that same tag is what old code gets, so both write to the same place.
 *
 * <p>26.4 copy (tinkers12): the same, written against 26.4 so that it ports (registry lookups are HolderGetter.Provider
 * there). world26 added what 26.4 changed beyond a rename: making and loading entities from a tag (EntitySpawnRequest),
 * typeOf (EntityType.by an input) and world data (SavedDataType takes an Identifier, SavedDataStorage keeps it).
 */
public final class WorldSaves {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");

    /** Old code logged what it could not read; so does this. */
    private static final ProblemReporter LOGGED = new ProblemReporter() {
        @Override public ProblemReporter forChild(PathElement child) { return this; }
        @Override public void report(Problem problem) { LOG.warn("While loading or saving: {}", problem.description()); }
    };
    private static final MapCodec<CompoundTag> WHOLE = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    private WorldSaves() {}

    /** The tag behind an input, for an override that reads it. */
    public static CompoundTag readTag(ValueInput in) {
        return in instanceof TagInputAccess t ? t.universalcraft$tag() : in.read(WHOLE).orElseGet(CompoundTag::new);
    }

    /** The tag behind an output, for an override that writes to it. */
    public static CompoundTag writeTag(ValueOutput out) {
        if (out instanceof TagOutputAccess t) return t.universalcraft$tag();
        throw new UnsupportedOperationException("Cannot save old data to " + out.getClass().getName());
    }

    static ValueInput input(CompoundTag tag, HolderLookup.Provider p) { return TagValueInput.create(LOGGED, p, tag); }
    static ValueOutput output(CompoundTag tag, HolderLookup.Provider p) {
        DynamicOps<Tag> ops = p.createSerializationContext(NbtOps.INSTANCE);
        return TagOutputAccess.universalcraft$create(LOGGED, ops, tag);
    }

    public static ValueInput entityInput(CompoundTag tag, Entity e) { return input(tag, WorldRegistries.of(e)); }
    public static ValueOutput entityOutput(CompoundTag tag, Entity e) { return output(tag, WorldRegistries.of(e)); }
    public static ValueInput blockInput(CompoundTag tag, BlockEntity e) { return input(tag, WorldRegistries.of(e)); }
    public static ValueOutput blockOutput(CompoundTag tag, BlockEntity e) { return output(tag, WorldRegistries.of(e)); }
    public static ValueInput blockInputWith(CompoundTag tag, HolderLookup.Provider p) { return input(tag, p); }
    public static ValueOutput blockOutputWith(CompoundTag tag, HolderLookup.Provider p) { return output(tag, p); }
    /** 26.4 hands out a HolderGetter.Provider; inputs made here hold the HolderLookup.Provider they were given. */
    public static HolderLookup.Provider lookup(ValueInput in) { return in.lookup() instanceof HolderLookup.Provider p ? p : WorldRegistries.current(); }
    public static HolderLookup.Provider registries(BlockEntity e) { return WorldRegistries.of(e); }

    // Block entities

    /** BlockEntity.load of 1.20.1, called from outside. */
    public static void loadBlock(BlockEntity e, CompoundTag tag) { e.loadCustomOnly(blockInput(tag, e)); }
    public static void loadCustomOnly(BlockEntity e, CompoundTag tag, HolderLookup.Provider p) { e.loadCustomOnly(input(tag, p)); }
    public static void loadWithComponents(BlockEntity e, CompoundTag tag, HolderLookup.Provider p) { e.loadWithComponents(input(tag, p)); }
    public static CompoundTag fullTag(BlockEntity e) { return e.saveWithFullMetadata(WorldRegistries.of(e)); }
    public static CompoundTag idTag(BlockEntity e) { return idTagWith(e, WorldRegistries.of(e)); }
    public static CompoundTag idTagWith(BlockEntity e, HolderLookup.Provider p) {
        CompoundTag tag = new CompoundTag();
        e.saveWithId(output(tag, p));
        return tag;
    }
    public static CompoundTag plainTag(BlockEntity e) { return e.saveWithoutMetadata(WorldRegistries.of(e)); }
    public static CompoundTag updateTag(BlockEntity e) { return e.getUpdateTag(WorldRegistries.of(e)); }
    public static BlockEntity loadStatic(BlockPos pos, BlockState state, CompoundTag tag) {
        return BlockEntity.loadStatic(pos, state, tag, WorldRegistries.current());
    }
    public static void addEntityType(CompoundTag tag, BlockEntityType<?> type) { BlockEntity.addEntityType(output(tag, WorldRegistries.current()), type); }

    public static void setBlockEntityData(ItemStack stack, BlockEntityType<?> type, CompoundTag tag) {
        BlockItem.setBlockEntityData(stack, type, (TagValueOutput) output(tag, WorldRegistries.current()));
    }

    @SuppressWarnings("deprecation")
    public static void saveToItemWith(BlockEntity e, ItemStack stack, HolderLookup.Provider p) {
        TagValueOutput out = (TagValueOutput) output(new CompoundTag(), p);
        e.saveCustomOnly(out);
        e.removeComponentsFromTag(out);
        BlockItem.setBlockEntityData(stack, e.getType(), out);
        stack.applyComponents(e.collectComponents());
    }

    public static void saveToItem(BlockEntity e, ItemStack stack) { saveToItemWith(e, stack, WorldRegistries.of(e)); }

    // Containers

    public static void loadItemsWith(CompoundTag tag, NonNullList<ItemStack> items, HolderLookup.Provider p) { ContainerHelper.loadAllItems(input(tag, p), items); }
    public static void loadItems(CompoundTag tag, NonNullList<ItemStack> items) { loadItemsWith(old(tag, "Items"), items, WorldRegistries.current()); }
    public static CompoundTag saveItemsWith(CompoundTag tag, NonNullList<ItemStack> items, HolderLookup.Provider p) { return saveItemsAlwaysWith(tag, items, true, p); }
    public static CompoundTag saveItemsAlwaysWith(CompoundTag tag, NonNullList<ItemStack> items, boolean always, HolderLookup.Provider p) {
        ContainerHelper.saveAllItems(output(tag, p), items, always);
        return tag;
    }
    public static CompoundTag saveItems(CompoundTag tag, NonNullList<ItemStack> items) { return saveItemsAlwaysWith(tag, items, true, WorldRegistries.current()); }
    public static CompoundTag saveItemsAlways(CompoundTag tag, NonNullList<ItemStack> items, boolean always) {
        return saveItemsAlwaysWith(tag, items, always, WorldRegistries.current());
    }

    /** A copy with the stacks in a list brought up to date; the game does not know the data of mods and leaves it as it was. */
    private static CompoundTag old(CompoundTag tag, String key) {
        net.minecraft.nbt.ListTag list = WorldNbt.getList(tag, key, Tag.TAG_COMPOUND);
        if (list.isEmpty()) return tag;
        net.minecraft.nbt.ListTag now = new net.minecraft.nbt.ListTag();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag one = WorldNbt.getCompoundAt(list, i), fixed = WorldStacks.modern(one);
            if (one.contains("Slot")) fixed.put("Slot", one.get("Slot"));
            now.add(fixed);
        }
        CompoundTag out = tag.copy();
        out.put(key, now);
        return out;
    }

    // Entities

    public static void loadEntity(Entity e, CompoundTag tag) { e.load(entityInput(tag, e)); }
    public static CompoundTag saveEntityWithoutId(Entity e, CompoundTag tag) { e.saveWithoutId(entityOutput(tag, e)); return tag; }
    private static final ThreadLocal<ArrayDeque<SynchedEntityData.Builder>> DEFINING = ThreadLocal.withInitial(ArrayDeque::new);

    public static void defining(SynchedEntityData.Builder b) { DEFINING.get().push(b); }
    public static void defined(SynchedEntityData.Builder b) { DEFINING.get().removeFirstOccurrence(b); }
    public static SynchedEntityData.Builder builder() {
        SynchedEntityData.Builder b = DEFINING.get().peek();
        if (b == null) throw new IllegalStateException("Entity data can only be defined while the entity is being made");
        return b;
    }
    /** The data itself does not exist yet when this is called, so it is null. */
    public static <T> void define(SynchedEntityData unused, EntityDataAccessor<T> key, T value) { builder().define(key, value); }

    // world26: entities from a tag. 26.4 asks for an EntitySpawnRequest, the reason plus whether to skip the spawn checks,
    // which its own reason-only methods pass as false.

    private static EntitySpawnRequest loading() { return new EntitySpawnRequest(EntitySpawnReason.LOAD, false); }

    public static Optional<Entity> createEntity(CompoundTag tag, Level level) {
        return EntityType.create(input(tag, level.registryAccess()), level, loading());
    }
    public static Entity loadRecursive(CompoundTag tag, Level level, Function<Entity, Entity> each) {
        return EntityType.loadEntityRecursive(tag, level, loading(), each::apply);
    }
    public static Stream<Entity> loadAll(java.util.List<? extends Tag> tags, Level level) {
        return tags.stream().map(t -> loadRecursive((CompoundTag) t, level, Function.identity())).filter(java.util.Objects::nonNull);
    }
    /** EntityType.by(tag): 26.4 reads the type from an input. */
    public static Optional<EntityType<?>> typeOf(CompoundTag tag) {
        return EntityType.by(input(tag, WorldRegistries.current()));
    }

    // world26: world data. 26.4 names it by an Identifier (an old name without a namespace is under minecraft:, so the
    // file is data/minecraft/NAME.dat instead of data/NAME.dat) and keeps it in a SavedDataStorage.

    /** Found by the names it has in a mod that was converted. */
    private static final ClassValue<MethodHandle> SAVE = new ClassValue<>() {
        @Override protected MethodHandle computeValue(Class<?> type) {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) {
                for (Method m : c.getDeclaredMethods()) {
                    Class<?>[] p = m.getParameterTypes();
                    if (m.isBridge() || !m.getName().equals("method_75") && !m.getName().equals("save") || p.length < 1 || p.length > 2
                        || p[0] != CompoundTag.class || p.length == 2 && p[1] != HolderLookup.Provider.class) continue;
                    try {
                        m.setAccessible(true);
                        MethodHandle h = MethodHandles.lookup().unreflect(m);
                        return p.length == 2 ? h : MethodHandles.dropArguments(h, 2, HolderLookup.Provider.class);
                    } catch (IllegalAccessException e) {
                        throw new IllegalStateException(e);
                    }
                }
            }
            throw new IllegalStateException(type.getName() + " has no method to save it");
        }
    };

    private static CompoundTag save(SavedData data, HolderLookup.Provider p) {
        try {
            return (CompoundTag) SAVE.get(data.getClass()).invoke(data, new CompoundTag(), p);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    /** Two of these are equal when their names are, so each call can make its own. The kind of fix matters only to old files. */
    private static <T extends SavedData> SavedDataType<T> type(String id, Supplier<T> make, BiFunction<CompoundTag, HolderLookup.Provider, T> load) {
        Codec<T> codec = CompoundTag.CODEC.xmap(tag -> load.apply(tag, WorldRegistries.current()), data -> save(data, WorldRegistries.current()));
        return new SavedDataType<>(Identifier.parse(id), make, codec, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    }

    public static <T extends SavedData> T getOrMake(SavedDataStorage s, Function<CompoundTag, T> load, Supplier<T> make, String id) {
        return s.computeIfAbsent(type(id, make, (tag, p) -> load.apply(tag)));
    }
    public static <T extends SavedData> T getData(SavedDataStorage s, Function<CompoundTag, T> load, String id) {
        return s.get(WorldSaves.<T>type(id, () -> null, (tag, p) -> load.apply(tag)));
    }
    public static <T extends SavedData> T getOrMakeWith(SavedDataStorage s, SavedDataFactory<T> f, String id) {
        return s.computeIfAbsent(type(id, f.comp_1590(), f.comp_1591()));
    }
    public static <T extends SavedData> T getDataWith(SavedDataStorage s, SavedDataFactory<T> f, String id) {
        return s.get(type(id, f.comp_1590(), f.comp_1591()));
    }
    public static void setData(SavedDataStorage s, String id, SavedData data) {
        s.set(type(id, () -> data, (tag, p) -> data), data);
    }
}

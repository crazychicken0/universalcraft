package dev.universalcraft.shim;

import com.mojang.serialization.Dynamic;
import dev.universalcraft.world.LiveData;
import dev.universalcraft.world.mixin.CustomDataAccess;
import java.util.Optional;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Item stacks. Up to 1.20.4 a stack had one tag that mods read and wrote in place. It is kept as the custom data of the
 * stack, which the game saves, sends and compares. What the game itself put into the tag, such as damage or enchantments,
 * now lies in components of its own: a tag that is set or loaded is taken apart into them, but reading it back does not
 * show them.
 */
public final class WorldStacks {
    private static final int VERSION_1_20_1 = 3465;
    /** What the game kept in the tag of a stack. */
    private static final Set<String> GAME_KEYS = Set.of("Damage", "Unbreakable", "display", "Enchantments", "StoredEnchantments", "RepairCost",
        "AttributeModifiers", "CanDestroy", "CanPlaceOn", "HideFlags", "BlockEntityTag", "BlockStateTag", "EntityTag", "Potion", "CustomPotionEffects",
        "CustomPotionColor", "SkullOwner", "Trim", "Fireworks", "Explosion", "ChargedProjectiles", "Charged", "Items", "pages", "title", "author",
        "generation", "map", "Decorations", "LodestonePos", "LodestoneDimension", "LodestoneTracked", "Recipes", "CustomModelData", "effects",
        "DebugProperty", "BucketVariantTag", "instrument");

    private WorldStacks() {}

    private static boolean live(CustomData data) { return ((LiveData) (Object) data).universalcraft$isLive(); }

    public static CompoundTag getTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        // Data may be shared with other stacks, so this one gets its own before it can be written to.
        return live(data) ? ((CustomDataAccess) (Object) data).universalcraft$tag() : attach(stack, data.copyTag());
    }

    private static CompoundTag attach(ItemStack stack, CompoundTag tag) {
        CustomData data = CustomDataAccess.universalcraft$create(tag);
        ((LiveData) (Object) data).universalcraft$setLive();
        stack.set(DataComponents.CUSTOM_DATA, data);
        return tag;
    }

    /** Gives a fresh copy of a stack its own tag, if the original has handed out one. */
    public static void detach(ItemStack copy) {
        if (copy.isEmpty()) return;
        CustomData data = copy.get(DataComponents.CUSTOM_DATA);
        if (data != null && live(data)) copy.set(DataComponents.CUSTOM_DATA, CustomData.of(data.copyTag()));
    }

    public static boolean hasTag(ItemStack stack) {
        CompoundTag tag = stack.isEmpty() ? null : getTag(stack);
        return tag != null && !tag.isEmpty();
    }

    public static CompoundTag getOrCreateTag(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        return tag != null ? tag : attach(stack, new CompoundTag());
    }

    public static CompoundTag getOrCreateElement(ItemStack stack, String key) {
        CompoundTag tag = getOrCreateTag(stack);
        if (tag.get(key) instanceof CompoundTag found) return found;
        CompoundTag made = new CompoundTag();
        tag.put(key, made);
        return made;
    }

    public static CompoundTag getElement(ItemStack stack, String key) {
        CompoundTag tag = getTag(stack);
        return tag != null && tag.get(key) instanceof CompoundTag found ? found : null;
    }

    public static void addElement(ItemStack stack, String key, Tag value) {
        CompoundTag tag = getOrCreateTag(stack);
        tag.put(key, value);
        if (GAME_KEYS.contains(key)) applyGameKeys(stack, tag);
    }

    public static void removeKey(ItemStack stack, String key) {
        CompoundTag tag = getTag(stack);
        if (tag == null || !tag.contains(key)) return;
        // members26: through the live key set, as CompoundTag.remove returns the removed tag since 26.1 (same on both).
        tag.keySet().remove(key);
        if (tag.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
    }

    public static void setTag(ItemStack stack, CompoundTag tag) {
        if (tag == null) {
            stack.remove(DataComponents.CUSTOM_DATA);
            return;
        }
        attach(stack, tag);
        applyGameKeys(stack, tag);
    }

    private static void applyGameKeys(ItemStack stack, CompoundTag tag) {
        if (stack.isEmpty() || tag.keySet().stream().noneMatch(GAME_KEYS::contains)) return;
        CompoundTag old = new CompoundTag();
        old.putString("id", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        old.putByte("Count", (byte) 1);
        CompoundTag known = new CompoundTag();
        tag.forEach((key, value) -> { if (GAME_KEYS.contains(key)) known.put(key, value.copy()); });
        old.put("tag", known);
        DataComponentPatch patch = parse(modern(old), WorldRegistries.current()).getComponentsPatch();
        stack.applyComponents(patch.forget(type -> type == DataComponents.CUSTOM_DATA));
    }

    /** A stack as saved now, from one saved by any version since 1.20.1. */
    static CompoundTag modern(CompoundTag tag) {
        if (tag.contains("components") || tag.contains("count") || !tag.contains("Count") && !tag.contains("tag")) return tag.copy();
        Dynamic<Tag> old = new Dynamic<>(NbtOps.INSTANCE, tag.copy());
        return (CompoundTag) DataFixers.getDataFixer().update(References.ITEM_STACK, old, VERSION_1_20_1,
            SharedConstants.getCurrentVersion().dataVersion().version()).getValue();
    }

    private static ItemStack parse(CompoundTag tag, HolderLookup.Provider p) {
        return ItemStack.OPTIONAL_CODEC.parse(p.createSerializationContext(NbtOps.INSTANCE), tag).result().orElse(ItemStack.EMPTY);
    }

    /** ItemStack.of: an empty stack if it cannot be read. */
    /** client27: Forge's ItemStack.serializeNBT(). */
    public static CompoundTag serialize(ItemStack stack) {
        return save(stack, new CompoundTag());
    }

    public static ItemStack of(CompoundTag tag) {
        if (!(tag.get("id") instanceof net.minecraft.nbt.StringTag)) return ItemStack.EMPTY;
        return parse(modern(tag), WorldRegistries.current());
    }

    /** Written as today and with the old count and tag, so that a mod which looks at what it wrote finds it. */
    public static CompoundTag save(ItemStack stack, CompoundTag tag) {
        if (stack.isEmpty()) {
            tag.putString("id", "minecraft:air");
            tag.putByte("Count", (byte) 0);
            return tag;
        }
        tag.merge((CompoundTag) ItemStack.CODEC.encodeStart(WorldRegistries.ops(), stack).getOrThrow());
        tag.putByte("Count", (byte) stack.getCount());
        CompoundTag own = getTag(stack);
        if (own != null) tag.put("tag", own.copy());
        return tag;
    }

    // 1.20.5 to 1.21.5: with registries

    public static Tag saveWith(ItemStack stack, HolderLookup.Provider p) { return saveInto(stack, p, new CompoundTag()); }
    public static Tag saveInto(ItemStack stack, HolderLookup.Provider p, Tag prefix) {
        if (stack.isEmpty()) throw new IllegalStateException("Cannot encode empty ItemStack");
        return ItemStack.CODEC.encode(stack, p.createSerializationContext(NbtOps.INSTANCE), prefix).getOrThrow();
    }
    public static Tag saveOptional(ItemStack stack, HolderLookup.Provider p) { return stack.isEmpty() ? new CompoundTag() : saveWith(stack, p); }
    public static Optional<ItemStack> parseWith(HolderLookup.Provider p, Tag tag) {
        return ItemStack.CODEC.parse(p.createSerializationContext(NbtOps.INSTANCE), tag)
            .resultOrPartial(e -> org.slf4j.LoggerFactory.getLogger("UniversalCraft").error("Tried to load invalid item: '{}'", e));
    }
    public static ItemStack parseOptional(HolderLookup.Provider p, CompoundTag tag) { return tag.isEmpty() ? ItemStack.EMPTY : parseWith(p, tag).orElse(ItemStack.EMPTY); }

    // Packets

    private static RegistryFriendlyByteBuf registries(FriendlyByteBuf buf) {
        return buf instanceof RegistryFriendlyByteBuf r ? r : new RegistryFriendlyByteBuf(buf, WorldRegistries.current());
    }
    public static ItemStack readItem(FriendlyByteBuf buf) { return ItemStack.OPTIONAL_STREAM_CODEC.decode(registries(buf)); }
    public static FriendlyByteBuf writeItem(FriendlyByteBuf buf, ItemStack stack) {
        ItemStack.OPTIONAL_STREAM_CODEC.encode(registries(buf), stack);
        return buf;
    }
    public static Component readComponent(FriendlyByteBuf buf) { return ComponentSerialization.TRUSTED_STREAM_CODEC.decode(registries(buf)); }
    public static FriendlyByteBuf writeComponent(FriendlyByteBuf buf, Component c) {
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(registries(buf), c);
        return buf;
    }
    public static FriendlyByteBuf writeNbt(FriendlyByteBuf buf, CompoundTag tag) { return buf.writeNbt(tag); }
    public static CompoundTag readNbtWith(FriendlyByteBuf buf, net.minecraft.nbt.NbtAccounter quota) { return (CompoundTag) buf.readNbt(quota); }
    public static CompoundTag readAnySizeNbt(FriendlyByteBuf buf) { return (CompoundTag) buf.readNbt(net.minecraft.nbt.NbtAccounter.unlimitedHeap()); }
    public static <T> T readById(FriendlyByteBuf buf, net.minecraft.core.IdMap<T> ids) { return ids.byId(buf.readVarInt()); }
    public static <T> void writeId(FriendlyByteBuf buf, net.minecraft.core.IdMap<T> ids, T value) {
        int id = ids.getId(value);
        if (id == -1) throw new IllegalArgumentException("Can't find id for '" + value + "' in map " + ids);
        buf.writeVarInt(id);
    }

    public static ItemStack empty() { return ItemStack.EMPTY; }

    // Names and the rest

    public static boolean hasCustomName(ItemStack stack) { return stack.has(DataComponents.CUSTOM_NAME); }
    public static ItemStack setName(ItemStack stack, Component name) {
        if (name == null) stack.remove(DataComponents.CUSTOM_NAME);
        else stack.set(DataComponents.CUSTOM_NAME, name);
        return stack;
    }
    public static void resetName(ItemStack stack) { stack.remove(DataComponents.CUSTOM_NAME); }
    public static boolean sameItemAndTag(ItemStack a, ItemStack b) { return ItemStack.isSameItemSameComponents(a, b); }
    public static boolean isEdible(ItemStack stack) { return stack.has(DataComponents.FOOD); }
    public static int baseRepairCost(ItemStack stack) { return stack.getOrDefault(DataComponents.REPAIR_COST, 0); }
    public static void setRepairCost(ItemStack stack, int cost) {
        if (cost > 0) stack.set(DataComponents.REPAIR_COST, cost);
        else stack.remove(DataComponents.REPAIR_COST);
    }
    public static FoodProperties food(net.minecraft.world.item.Item item) { return item.components().get(DataComponents.FOOD); }
    public static boolean isItemEdible(net.minecraft.world.item.Item item) { return item.components().has(DataComponents.FOOD); }
    public static CompoundTag blockEntityTag(ItemStack stack) {
        net.minecraft.world.item.component.TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        return data == null ? null : data.copyTagWithoutId();
    }
}

package dev.universalcraft.forge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import dev.universalcraft.shim.IngredientJson;
import dev.universalcraft.shim.OldIngredientValue;
import dev.universalcraft.shim.OldItemValue;
import dev.universalcraft.shim.OldTagValue;
import dev.universalcraft.shim.WorldMore;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.AbstractIngredient;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.IIngredientSerializer;
import net.minecraftforge.common.crafting.VanillaIngredientSerializer;

/**
 * Forge's ingredient machinery: the serializer registry CraftingHelper keeps, reading ingredients from JSON and the
 * network as Forge's CraftingHelper and Ingredient did, the empty ingredient, and the counter that tells cached item
 * lists that tags were reloaded.
 */
public final class ForgeIngredients {
    private static final Map<ResourceLocation, IIngredientSerializer<?>> SERIALIZERS = new ConcurrentHashMap<>();
    private static final Map<IIngredientSerializer<?>, ResourceLocation> IDS = new ConcurrentHashMap<>();
    private static final AtomicInteger INVALIDATION = new AtomicInteger();
    private static volatile Ingredient empty;
    private static boolean listening;

    private ForgeIngredients() { }

    static {
        // As Forge's CraftingHelper: the game's own kind of ingredient is "minecraft:item", and Forge's own kinds.
        // (forge:partial_nbt is not written yet; data using them reports an unknown type.)
        register(ResourceLocation.parse("minecraft:item"), VanillaIngredientSerializer.INSTANCE);
        register(ResourceLocation.parse("forge:compound"), net.minecraftforge.common.crafting.CompoundIngredient.Serializer.INSTANCE);
        register(ResourceLocation.parse("forge:nbt"), net.minecraftforge.common.crafting.StrictNBTIngredient.Serializer.INSTANCE);
        register(ResourceLocation.parse("forge:intersection"), net.minecraftforge.common.crafting.IntersectionIngredient.Serializer.INSTANCE);
        register(ResourceLocation.parse("forge:difference"), net.minecraftforge.common.crafting.DifferenceIngredient.Serializer.INSTANCE);
    }

    /** Forge's Ingredient.EMPTY: no entries; it matches only the empty stack. */
    public static Ingredient empty() {
        Ingredient e = empty;
        if (e == null) {
            synchronized (ForgeIngredients.class) {
                if (empty == null) empty = new ForgeVanillaIngredient(Stream.empty());
                e = empty;
            }
        }
        return e;
    }

    public static int invalidation() {
        return INVALIDATION.get();
    }

    /** Forge's Ingredient.invalidateAll, called when tags are loaded. */
    public static void invalidateAll() {
        INVALIDATION.incrementAndGet();
    }

    public static synchronized <T extends Ingredient> IIngredientSerializer<T> register(ResourceLocation id, IIngredientSerializer<T> serializer) {
        if (SERIALIZERS.containsKey(id)) throw new IllegalStateException("Duplicate recipe ingredient serializer: " + id);
        if (IDS.containsKey(serializer)) throw new IllegalStateException("Duplicate recipe ingredient serializer: " + id + " " + serializer);
        SERIALIZERS.put(id, serializer);
        IDS.put(serializer, id);
        if (loaded("fabric-recipe-api-v1")) ForgeIngredientBridge.register(id, serializer);
        if (!listening && loaded("fabric-lifecycle-events-v1")) {
            listening = true;
            ForgeTagEvents.onTagsLoaded(ForgeIngredients::invalidateAll);
        }
        return serializer;
    }

    public static ResourceLocation id(IIngredientSerializer<?> serializer) {
        return IDS.get(serializer);
    }

    /** CraftingHelper.getIngredient(JsonElement, boolean) as in Forge 1.20.1. */
    public static Ingredient fromJson(JsonElement json, boolean canBeEmpty) {
        if (json == null || json.isJsonNull()) throw new JsonSyntaxException("Json cannot be null");
        if (json.isJsonArray()) {
            List<Ingredient> custom = new ArrayList<>();
            List<OldIngredientValue> vanilla = new ArrayList<>();
            for (JsonElement e : json.getAsJsonArray()) {
                Ingredient i = fromJson(e, canBeEmpty);
                if (i instanceof ForgeVanillaIngredient v) java.util.Collections.addAll(vanilla, v.universalcraft$values());
                else if (i instanceof AbstractIngredient) custom.add(i);
                else vanilla.addAll(values(e));
            }
            if (!vanilla.isEmpty()) custom.add(fromValues(vanilla.stream()));
            if (custom.isEmpty()) {
                if (canBeEmpty) return empty();
                throw new JsonSyntaxException("Item array cannot be empty, at least one item must be defined");
            }
            return net.minecraftforge.common.crafting.CompoundIngredient.of(custom.toArray(Ingredient[]::new));
        }
        if (!json.isJsonObject()) throw new JsonSyntaxException("Expcted ingredient to be a object or array of objects");
        JsonObject obj = json.getAsJsonObject();
        String type = GsonHelper.getAsString(obj, "type", "minecraft:item");
        if (type.isEmpty()) throw new JsonSyntaxException("Ingredient type can not be an empty string");
        IIngredientSerializer<?> serializer = SERIALIZERS.get(ResourceLocation.parse(type));
        if (serializer == null) throw new JsonSyntaxException("Unknown ingredient type: " + type);
        return serializer.parse(obj);
    }

    /** The entries a plain ingredient's JSON gives (one object, or what a list of them gives). */
    private static List<OldIngredientValue> values(JsonElement e) {
        if (e.isJsonObject()) return List.of(valueFromJson(e.getAsJsonObject()));
        List<OldIngredientValue> out = new ArrayList<>();
        for (JsonElement x : e.getAsJsonArray()) out.addAll(values(x));
        return out;
    }

    /** Ingredient.valueFromJson: {"item": id} or {"tag": id}; other keys are ignored, as they were. */
    public static OldIngredientValue valueFromJson(JsonObject json) {
        if (json.has("item") && json.has("tag")) throw new JsonParseException("An ingredient entry is either a tag or an item, not both");
        if (json.has("item")) return new OldItemValue(new ItemStack(CraftingHelper.getItem(GsonHelper.getAsString(json, "item"), true)));
        if (json.has("tag")) return new OldTagValue(TagKey.create(Registries.ITEM, ResourceLocation.parse(GsonHelper.getAsString(json, "tag"))));
        throw new JsonParseException("An ingredient entry needs either a tag or an item");
    }

    /**
     * Ingredient.fromValues: no entries give the empty ingredient; plain items, or one tag, the game's own
     * ingredient; anything else (mixed tags and items, entries of the mod's own kinds) keeps its entries.
     */
    public static Ingredient fromValues(Stream<? extends OldIngredientValue> stream) {
        List<OldIngredientValue> values = stream.map(v -> (OldIngredientValue) v).toList();
        if (values.isEmpty()) return empty();
        if (values.size() == 1 && values.get(0).getClass() == OldTagValue.class) return WorldMore.ofTag(((OldTagValue) values.get(0)).universalcraft$tag());
        List<Item> items = new ArrayList<>();
        for (OldIngredientValue v : values) {
            if (v.getClass() != OldItemValue.class) return new ForgeVanillaIngredient(values.stream());
            ItemStack s = ((OldItemValue) v).universalcraft$stack();
            if (s.isEmpty() || s.getCount() != 1 || !s.getComponentsPatch().isEmpty()) return new ForgeVanillaIngredient(values.stream());
            items.add(s.getItem());
        }
        return Ingredient.of(items.stream());
    }

    /** The ingredient as a Forge one: the game's own ingredients become ForgeVanillaIngredients of their items. */
    public static AbstractIngredient forge(Ingredient i) {
        if (i instanceof AbstractIngredient a) return a;
        return new ForgeVanillaIngredient(java.util.Arrays.stream(WorldMore.getItems(i)).map(OldItemValue::new));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void write(IIngredientSerializer serializer, FriendlyByteBuf buf, Ingredient ingredient) {
        serializer.write(buf, ingredient);
    }

    /** Forge's toNetwork for ingredients that are not the game's: -1, the serializer's id, then its data. Returns whether it wrote. */
    public static boolean toNetwork(Ingredient ingredient, FriendlyByteBuf buf) {
        if (!(ingredient instanceof AbstractIngredient a)) return false;
        IIngredientSerializer<?> serializer = a.getSerializer();
        ResourceLocation id = IDS.get(serializer);
        if (id == null) throw new IllegalStateException("Forge ingredient serializer not registered with CraftingHelper: " + serializer);
        buf.writeVarInt(-1);
        buf.writeResourceLocation(id);
        write(serializer, buf, ingredient);
        return true;
    }

    /** Reads what toNetwork wrote, or returns null (with nothing read) for the game's own form. */
    public static Ingredient fromNetwork(FriendlyByteBuf buf) {
        int at = buf.readerIndex();
        if (buf.readVarInt() != -1) {
            buf.readerIndex(at);
            return null;
        }
        return fromNetwork(buf.readResourceLocation(), buf);
    }

    /** CraftingHelper.getIngredient(ResourceLocation, FriendlyByteBuf). */
    public static Ingredient fromNetwork(ResourceLocation type, FriendlyByteBuf buf) {
        IIngredientSerializer<?> serializer = SERIALIZERS.get(type);
        if (serializer == null) throw new IllegalArgumentException("Can not deserialize unknown Ingredient type: " + type);
        return serializer.parse(buf);
    }

    /**
     * Fabric API's map codec for a Forge serializer: the ingredient's Forge JSON, inline beside Fabric's type key.
     * The game's kind ("minecraft:item") and Forge's compound ingredient write lists, which go under "values".
     */
    static MapCodec<AbstractIngredient> jsonCodec(ResourceLocation id, IIngredientSerializer<?> serializer) {
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return Stream.empty();
            }

            @Override
            public <T> DataResult<AbstractIngredient> decode(DynamicOps<T> ops, MapLike<T> input) {
                JsonObject json = new JsonObject();
                input.entries().forEach(p -> ops.getStringValue(p.getFirst()).result().ifPresent(k -> {
                    if (!k.equals("fabric:type")) json.add(k, ops.convertTo(JsonOps.INSTANCE, p.getSecond()));
                }));
                json.addProperty("type", id.toString());
                try {
                    Ingredient i = listed(serializer) && json.has("values") ? fromJson(json.get("values"), true) : serializer.parse(json);
                    return DataResult.success(forge(i));
                } catch (RuntimeException e) {
                    return DataResult.error(() -> "Forge ingredient " + id + ": " + e.getMessage());
                }
            }

            @Override
            public <T> RecordBuilder<T> encode(AbstractIngredient input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                JsonElement json = input.toJson();
                if (json.isJsonObject()) {
                    json.getAsJsonObject().entrySet().forEach(e -> {
                        if (!e.getKey().equals("type")) prefix.add(e.getKey(), JsonOps.INSTANCE.convertTo(ops, e.getValue()));
                    });
                } else {
                    prefix.add("values", JsonOps.INSTANCE.convertTo(ops, json));
                }
                return prefix;
            }
        };
    }

    private static boolean listed(IIngredientSerializer<?> serializer) {
        return serializer == VanillaIngredientSerializer.INSTANCE || serializer == net.minecraftforge.common.crafting.CompoundIngredient.Serializer.INSTANCE;
    }

    private static boolean loaded(String mod) {
        try {
            return FabricLoader.getInstance().isModLoaded(mod);
        } catch (RuntimeException | LinkageError e) { // outside a running game, as in the converter's own tests
            return false;
        }
    }

    /** Forge's toJson for an ingredient made of entries: the one entry's JSON, or a list of them. */
    static JsonElement valuesToJson(OldIngredientValue[] values) {
        if (values.length == 1) return values[0].universalcraft$serialize();
        JsonArray array = new JsonArray();
        for (OldIngredientValue v : values) array.add(v.universalcraft$serialize());
        return array;
    }

    /** The old JSON form of any ingredient (Forge's own write themselves). */
    public static JsonElement toJson(Ingredient i) {
        return i instanceof AbstractIngredient a ? a.toJson() : IngredientJson.toJson(i);
    }
}

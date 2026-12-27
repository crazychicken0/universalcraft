package dev.universalcraft.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Stands in for Component.Serializer, removed in 1.21.6. The members have the names mods refer to them by, both those of
 * 1.20.1, without registries, and those of 1.21.
 */
public class ComponentSerializer implements JsonDeserializer<MutableComponent>, JsonSerializer<Component> {
    public ComponentSerializer() {}

    public static String method_10867(Component c) { return WorldText.toJson(c, WorldRegistries.current()); }
    public static String method_10867(Component c, HolderLookup.Provider p) { return WorldText.toJson(c, p); }
    public static JsonElement method_10868(Component c) { return WorldText.toTree(c, WorldRegistries.current()); }
    public static JsonElement method_10874(Component c, HolderLookup.Provider p) { return WorldText.toTree(c, p); }
    public static MutableComponent method_10871(JsonElement json, HolderLookup.Provider p) { return WorldText.fromTree(json, p); }
    public static MutableComponent method_10872(JsonElement json) { return WorldText.fromTree(json, WorldRegistries.current()); }
    public static MutableComponent method_10872(JsonElement json, HolderLookup.Provider p) { return WorldText.fromTree(json, p); }
    public static MutableComponent method_10873(String json) { return WorldText.fromJsonLenient(json, WorldRegistries.current()); }
    public static MutableComponent method_10873(String json, HolderLookup.Provider p) { return WorldText.fromJsonLenient(json, p); }
    public static MutableComponent method_10877(String json) { return WorldText.fromJson(json, WorldRegistries.current()); }
    public static MutableComponent method_10877(String json, HolderLookup.Provider p) { return WorldText.fromJson(json, p); }

    /** toStableJson: keys in order, as the data generators and the loot of 1.20.1 wrote it. */
    public static String method_43858(Component c) { return net.minecraft.util.GsonHelper.toStableString(WorldText.toTree(c, WorldRegistries.current())); }

    @Override public MutableComponent deserialize(JsonElement json, Type type, JsonDeserializationContext context) { return method_10872(json); }
    @Override public JsonElement serialize(Component c, Type type, JsonSerializationContext context) { return method_10868(c); }
}
package dev.universalcraft.legacy.game;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class JsonUtils {
    public static String func_151206_a(JsonElement e, String name) {
        return e.getAsString();
    }

    public static boolean func_151209_a(JsonObject o, String name, boolean otherwise) {
        return o.has(name) ? o.get(name).getAsBoolean() : otherwise;
    }

    public static JsonArray func_151214_t(JsonObject o, String name) {
        return o.getAsJsonArray(name);
    }

    public static String func_151219_a(JsonObject o, String name, String otherwise) {
        return o.has(name) ? o.get(name).getAsString() : otherwise;
    }

    public static JsonObject func_152754_s(JsonObject o, String name) {
        return o.getAsJsonObject(name);
    }

    public static String func_151200_h(JsonObject o, String name) {
        return o.get(name).getAsString();
    }

    public static int func_151203_m(JsonObject o, String name) {
        return o.get(name).getAsInt();
    }
}

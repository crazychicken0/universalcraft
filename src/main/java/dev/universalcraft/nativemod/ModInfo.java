package dev.universalcraft.nativemod;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * {@code universalcraft.mod.json}: what a mod written for UniversalCraft says about itself. Shared by the mod and the
 * loader, so it names neither the game nor anything that is not on both class paths.
 */
public record ModInfo(String id, String version, String main, String name, String description, List<String> authors,
                      String license, Map<String, String> depends, List<String> warnings) {
    public static final String FILE = "universalcraft.mod.json";
    public static final int SCHEMA = 1;

    private static final Set<String> FIELDS = Set.of("schema", "id", "version", "main", "name", "description", "authors", "license", "depends");
    /** Fabric Loader's rule for mod ids, which the generated file has to pass. */
    private static final Pattern ID = Pattern.compile("[a-z][a-z0-9_-]{1,63}");
    private static final Pattern CLASS = Pattern.compile("([\\p{javaJavaIdentifierStart}][\\p{javaJavaIdentifierPart}]*\\.)*[\\p{javaJavaIdentifierStart}][\\p{javaJavaIdentifierPart}]*");
    private static final Set<String> RESERVED = Set.of("minecraft", "java", "fabricloader", "universalcraft");

    /** The file cannot be used; the message names the field and what is expected. */
    public static final class Bad extends Exception {
        Bad(String message) {
            super(message);
        }
    }

    public static ModInfo parse(String text) throws Bad {
        if (text.startsWith("\uFEFF")) text = text.substring(1);
        JsonElement root;
        try {
            root = new Gson().getAdapter(JsonElement.class).fromJson(text);
        } catch (IOException | RuntimeException e) {
            String why = e.getMessage() == null ? e.toString() : e.getMessage().lines().findFirst().orElse("");
            throw new Bad(FILE + " is not valid JSON: " + why);
        }
        if (root == null || !root.isJsonObject()) throw new Bad(FILE + " is not valid JSON: expected an object in { }");
        JsonObject o = root.getAsJsonObject();

        // First: a newer schema may give the other fields another meaning.
        JsonElement schema = o.get("schema");
        if (schema == null || !schema.isJsonPrimitive() || !schema.getAsJsonPrimitive().isNumber()
                || schema.getAsDouble() != Math.rint(schema.getAsDouble()) || schema.getAsDouble() < 1) {
            throw new Bad("\"schema\" " + (schema == null ? "is missing" : "is " + schema) + "; expected the number " + SCHEMA);
        }
        if (schema.getAsDouble() > SCHEMA) throw new Bad("\"schema\" is " + schema + ": this mod needs a newer UniversalCraft");

        String id = string(o, "id", true, "an id such as \"my_mod\"");
        if (!ID.matcher(id).matches()) {
            throw new Bad("\"id\" is \"" + id + "\"; expected 2 to 64 lower case letters, digits, _ or -, starting with a letter");
        }
        if (RESERVED.contains(id)) throw new Bad("\"id\" is \"" + id + "\", which is taken; expected an id of the mod's own");
        String version = string(o, "version", true, "a version such as \"1.0.0\"");
        String main = string(o, "main", true, "the name of the start class, such as \"com.example.MyMod\"");
        if (!CLASS.matcher(main).matches()) throw new Bad("\"main\" is \"" + main + "\"; expected a class name such as \"com.example.MyMod\"");
        String name = string(o, "name", false, "text");
        String description = string(o, "description", false, "text");
        String license = string(o, "license", false, "text");

        List<String> authors = new ArrayList<>();
        JsonElement a = o.get("authors");
        if (a != null) {
            if (!a.isJsonArray()) throw new Bad("\"authors\" is " + a + "; expected a list such as [\"Ada\"]");
            for (JsonElement e : a.getAsJsonArray()) {
                if (!isString(e)) throw new Bad("\"authors\" holds " + e + "; expected names in quotes");
                authors.add(e.getAsString());
            }
        }

        Map<String, String> depends = new LinkedHashMap<>();
        JsonElement d = o.get("depends");
        if (d != null) {
            if (!d.isJsonObject()) throw new Bad("\"depends\" is " + d + "; expected mod ids with versions, such as {\"other_mod\": \">=1.0\"}");
            for (var e : d.getAsJsonObject().entrySet()) {
                if (!isString(e.getValue())) throw new Bad("\"depends\" gives " + e.getKey() + " " + e.getValue() + "; expected a version range in quotes, such as \">=1.0\" or \"*\"");
                String range = e.getValue().getAsString();
                try {
                    VersionPredicate.parse(range);
                } catch (VersionParsingException x) {
                    throw new Bad("\"depends\" gives " + e.getKey() + " \"" + range + "\"; expected a version range such as \">=1.0\", \">=1.0 <2.0\" or \"*\"");
                }
                depends.put(e.getKey(), range);
            }
        }

        List<String> warnings = new ArrayList<>();
        for (String key : o.keySet()) if (!FIELDS.contains(key)) warnings.add("unknown field \"" + key + "\" is ignored");
        return new ModInfo(id, version, main, name == null ? id : name, description == null ? "" : description,
                List.copyOf(authors), license == null ? "" : license, java.util.Collections.unmodifiableMap(depends), List.copyOf(warnings));
    }

    private static boolean isString(JsonElement e) {
        return e instanceof JsonPrimitive p && p.isString();
    }

    private static String string(JsonObject o, String field, boolean required, String expected) throws Bad {
        JsonElement e = o.get(field);
        if (e == null) {
            if (required) throw new Bad("\"" + field + "\" is missing; expected " + expected);
            return null;
        }
        if (!isString(e) || required && e.getAsString().isBlank()) throw new Bad("\"" + field + "\" is " + e + "; expected " + expected);
        return e.getAsString();
    }
}

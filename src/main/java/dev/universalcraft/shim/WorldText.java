package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.net.URI;
import java.net.URISyntaxException;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ARGB;

/** Chat components, their events and packed colours. */
public final class WorldText {
    private WorldText() {}

    // Events were an action with a value up to 1.21.4

    public static ClickEvent click(ClickEvent.Action action, String value) {
        return switch (action) {
            case OPEN_URL -> new ClickEvent.OpenUrl(uri(value));
            case OPEN_FILE -> new ClickEvent.OpenFile(value);
            case RUN_COMMAND -> new ClickEvent.RunCommand(value);
            case SUGGEST_COMMAND -> new ClickEvent.SuggestCommand(value);
            case CHANGE_PAGE -> new ClickEvent.ChangePage(page(value));
            case COPY_TO_CLIPBOARD -> new ClickEvent.CopyToClipboard(value);
            default -> throw new IllegalArgumentException("No click action " + action + " with a text value");
        };
    }

    private static int page(String value) {
        // The old book screen ignored a click on something that is not a page number, as page numbers below 1 are ignored now.
        try { return Integer.parseInt(value); } catch (NumberFormatException e) { return 1; }
    }

    private static URI uri(String value) {
        try {
            return new URI(value);
        } catch (URISyntaxException e) {
            try {
                return new URI(null, value, null);
            } catch (URISyntaxException f) {
                throw new IllegalArgumentException("Not a link: " + value, f);
            }
        }
    }

    public static ClickEvent.Action clickAction(ClickEvent e) { return e.action(); }

    public static String clickValue(ClickEvent e) {
        return switch (e) {
            case ClickEvent.OpenUrl o -> o.uri().toString();
            case ClickEvent.OpenFile o -> o.path();
            case ClickEvent.RunCommand o -> o.command();
            case ClickEvent.SuggestCommand o -> o.command();
            case ClickEvent.ChangePage o -> Integer.toString(o.page());
            case ClickEvent.CopyToClipboard o -> o.value();
            default -> "";
        };
    }

    public static String clickActionName(ClickEvent.Action a) { return a.getSerializedName(); }
    public static String hoverActionName(HoverEvent.Action a) { return a.getSerializedName(); }

    public static ClickEvent.Action clickActionByName(String name) {
        for (ClickEvent.Action a : ClickEvent.Action.values()) if (a.getSerializedName().equals(name)) return a;
        return null;
    }

    public static HoverEvent.Action hoverActionByName(String name) {
        for (HoverEvent.Action a : HoverEvent.Action.values()) if (a.getSerializedName().equals(name)) return a;
        return null;
    }

    public static HoverEvent hover(HoverEvent.Action action, Object value) {
        return switch (action) {
            case SHOW_TEXT -> new HoverEvent.ShowText((Component) value);
            case SHOW_ITEM -> new HoverEvent.ShowItem(((HoverItemInfo) value).item);
            case SHOW_ENTITY -> new HoverEvent.ShowEntity((HoverEvent.EntityTooltipInfo) value);
        };
    }

    public static HoverEvent.Action hoverAction(HoverEvent e) { return e.action(); }

    /** The value if the event has this action, else null. */
    public static Object hoverValue(HoverEvent e, HoverEvent.Action action) {
        if (e.action() != action) return null;
        return switch (e) {
            case HoverEvent.ShowText t -> t.value();
            case HoverEvent.ShowItem i -> new HoverItemInfo(i.item());
            case HoverEvent.ShowEntity n -> n.entity();
            default -> null;
        };
    }

    // Fonts became descriptions in 1.21.9

    public static Style withFont(Style s, ResourceLocation font) { return s.withFont(font == null ? null : new FontDescription.Resource(font)); }
    /** Fonts that draw a sprite or a head have no name; the old method never saw one. */
    public static ResourceLocation getFont(Style s) { return s.getFont() instanceof FontDescription.Resource r ? r.id() : ResourceLocation.withDefaultNamespace("default"); }

    // Component.Serializer

    public static String toJson(Component c, HolderLookup.Provider p) {
        return new com.google.gson.GsonBuilder().disableHtmlEscaping().create().toJson(tree(c, p));
    }

    private static JsonElement tree(Component c, HolderLookup.Provider p) {
        return ComponentSerialization.CODEC.encodeStart(p.createSerializationContext(JsonOps.INSTANCE), c).getOrThrow(JsonParseException::new);
    }

    private static MutableComponent parse(JsonElement json, HolderLookup.Provider p) {
        if (json == null || json.isJsonNull()) return null;
        Component c = ComponentSerialization.CODEC.parse(p.createSerializationContext(JsonOps.INSTANCE), modern(json)).getOrThrow(JsonParseException::new);
        return c instanceof MutableComponent m ? m : c.copy();
    }

    /** Component JSON of before 1.21.5: clickEvent and hoverEvent with a value for all actions. */
    static JsonElement modern(JsonElement json) {
        if (json.isJsonArray()) {
            com.google.gson.JsonArray out = new com.google.gson.JsonArray();
            for (JsonElement e : json.getAsJsonArray()) out.add(modern(e));
            return out;
        }
        if (!json.isJsonObject()) return json;
        com.google.gson.JsonObject out = new com.google.gson.JsonObject();
        json.getAsJsonObject().asMap().forEach((key, value) -> {
            switch (key) {
                case "extra", "with", "separator" -> out.add(key, modern(value));
                case "clickEvent" -> out.add("click_event", clickJson(value.getAsJsonObject()));
                case "hoverEvent" -> out.add("hover_event", hoverJson(value.getAsJsonObject()));
                default -> out.add(key, value);
            }
        });
        return out;
    }

    private static JsonElement clickJson(com.google.gson.JsonObject old) {
        String action = old.get("action").getAsString();
        com.google.gson.JsonObject out = new com.google.gson.JsonObject();
        out.addProperty("action", action);
        String value = old.get("value").getAsString();
        switch (action) {
            case "open_url" -> out.addProperty("url", uri(value).toString());
            case "open_file" -> out.addProperty("path", value);
            case "run_command", "suggest_command" -> out.addProperty("command", value);
            case "change_page" -> out.addProperty("page", page(value));
            default -> out.addProperty("value", value);
        }
        return out;
    }

    private static JsonElement hoverJson(com.google.gson.JsonObject old) {
        String action = old.get("action").getAsString();
        JsonElement value = old.has("contents") ? old.get("contents") : old.get("value");
        com.google.gson.JsonObject out = new com.google.gson.JsonObject();
        out.addProperty("action", action);
        if (action.equals("show_text")) {
            out.add("value", modern(value));
        } else if (action.equals("show_item")) {
            if (value.isJsonObject()) value.getAsJsonObject().asMap().forEach(out::add);
            else out.add("id", value);
        } else if (value.isJsonObject()) {
            value.getAsJsonObject().asMap().forEach((k, v) -> out.add(k.equals("id") ? "uuid" : k.equals("type") ? "id" : k, k.equals("name") ? modern(v) : v));
        }
        return out;
    }

    public static JsonElement toTree(Component c, HolderLookup.Provider p) { return tree(c, p); }
    public static MutableComponent fromTree(JsonElement json, HolderLookup.Provider p) { return parse(json, p); }
    public static MutableComponent fromJson(String json, HolderLookup.Provider p) { return parse(JsonParser.parseString(json), p); }

    public static MutableComponent fromJsonLenient(String json, HolderLookup.Provider p) {
        com.google.gson.stream.JsonReader reader = new com.google.gson.stream.JsonReader(new java.io.StringReader(json));
        reader.setStrictness(com.google.gson.Strictness.LENIENT);
        return parse(JsonParser.parseReader(reader), p);
    }

    public static MutableComponent create(PlainTextContents c) { return MutableComponent.create(c); }
    public static int packed(int a, int r, int g, int b) { return ARGB.color(a, r, g, b); }
}
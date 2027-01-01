package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

import java.lang.ref.WeakReference;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Moonlight's old composite chain assigned one persistent shader per group. */
public final class MoonlightPostEffects {
    private static final Groups ACTIVE = new Groups();

    private MoonlightPostEffects() {}

    public static void toggle(Identifier shader, Object group) {
        if (shader == null && ACTIVE.effects.isEmpty()) return;
        ACTIVE.set(Minecraft.getInstance().level, shader, group);
    }

    /** GameRenderer.update has just rebuilt the vanilla queue for this frame. */
    public static void append(GameRenderer renderer) {
        if (ACTIVE.effects.isEmpty()) return;
        Minecraft client = Minecraft.getInstance();
        ACTIVE.append(client.level, renderer.getRequestedPostEffects(),
                id -> client.getShaderManager().getAvailablePostEffects().anyMatch(id::equals));
    }

    static final class Groups {
        private record Effect(Identifier source, Identifier id, float priority) {}

        private final Map<Object, Effect> effects = new LinkedHashMap<>();
        private final Set<Identifier> missing = new HashSet<>();
        private WeakReference<Object> level = new WeakReference<>(null);
        private List<Identifier> ordered = List.of();

        private void checkLevel(Object current) {
            if (current == null || !level.refersTo(current)) {
                effects.clear();
                ordered = List.of();
                level = new WeakReference<>(current);
            }
        }

        void set(Object current, Identifier shader, Object group) {
            checkLevel(current);
            if (current == null || group == null) return;
            Effect previous = effects.get(group);
            if (shader == null) {
                if (effects.remove(group) == null) return;
            } else {
                if (previous != null && previous.source.equals(shader)) return;
                effects.put(group, new Effect(shader, effectId(shader), priority(group)));
            }
            ordered = effects.values().stream().sorted(Comparator.comparingDouble(Effect::priority))
                    .map(Effect::id).distinct().toList();
        }

        void append(Object current, List<Identifier> requested, Predicate<Identifier> available) {
            checkLevel(current);
            for (Identifier id : ordered) {
                if (requested.contains(id)) continue;
                if (available.test(id)) requested.add(id);
                else if (missing.add(id)) LoggerFactory.getLogger("UniversalCraft").warn(
                        "Moonlight requested unavailable post effect {}. A compatible post_effect definition is required.", id);
            }
        }

        private static Identifier effectId(Identifier shader) {
            String path = shader.getPath();
            for (String prefix : List.of("shaders/post/", "post_effect/")) {
                if (path.startsWith(prefix) && path.endsWith(".json")) {
                    return shader.withPath(path.substring(prefix.length(), path.length() - ".json".length()));
                }
            }
            return shader;
        }

        // Moonlight is optional. Its Group record sorts by ascending priority.
        private static float priority(Object group) {
            try {
                return ((Number) group.getClass().getMethod("priority").invoke(group)).floatValue();
            } catch (ReflectiveOperationException ignored) {
                return 0;
            }
        }
    }
}

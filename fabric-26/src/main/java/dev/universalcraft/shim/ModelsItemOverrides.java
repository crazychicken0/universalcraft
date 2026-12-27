package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * ItemOverrides of mods made before 1.21.2 (gone since 1.21.4): picks the model to draw for a stack. Mods extend it to
 * choose models from the stack's data; {@link dev.universalcraft.models.ModelsItemModel26} asks it each time the item
 * is drawn, as the old item renderer did.
 *
 * <p>The "overrides" listed in model files compare item property values ({@link C27ItemProperties}) with thresholds;
 * as in 1.20.1, the last one whose every threshold is reached wins.
 */
public class ModelsItemOverrides {
    public static final ModelsItemOverrides EMPTY = new ModelsItemOverrides();

    private record Override_(Map<Identifier, Float> when, ModelsBakedModel model) {
    }

    private final List<Override_> entries;

    public ModelsItemOverrides() {
        entries = List.of();
    }

    private ModelsItemOverrides(List<Override_> entries) {
        this.entries = entries;
    }

    /** The overrides of a model file, with their models baked by {@code bake}; EMPTY if there are none. */
    static ModelsItemOverrides read(List<? extends JsonElement> list, Function<Identifier, ModelsBakedModel> bake) {
        List<Override_> out = new ArrayList<>();
        for (JsonElement e : list) {
            try {
                JsonObject o = e.getAsJsonObject();
                Map<Identifier, Float> when = new LinkedHashMap<>();
                for (Map.Entry<String, JsonElement> p : o.getAsJsonObject("predicate").entrySet()) {
                    when.put(Identifier.parse(p.getKey()), p.getValue().getAsFloat());
                }
                ModelsBakedModel model = bake.apply(Identifier.parse(o.get("model").getAsString()));
                if (model != null) out.add(new Override_(when, model));
            } catch (RuntimeException | LinkageError bad) {
                LoggerFactory.getLogger("UniversalCraft").warn("Could not read an item override {}: {}", e, bad.toString());
            }
        }
        return out.isEmpty() ? EMPTY : new ModelsItemOverrides(out);
    }

    public ModelsBakedModel resolve(ModelsBakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
        for (int i = entries.size() - 1; i >= 0; i--) {
            Override_ o = entries.get(i);
            boolean all = true;
            for (Map.Entry<Identifier, Float> p : o.when().entrySet()) {
                if (C27ItemProperties.value(p.getKey(), stack, level, entity, seed) < p.getValue()) {
                    all = false;
                    break;
                }
            }
            if (all) return o.model();
        }
        return model;
    }
}

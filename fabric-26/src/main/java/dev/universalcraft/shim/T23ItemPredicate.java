package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.predicates.DataComponentPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * tinkers23 (26.4): Forge's ItemPredicate as a base class for a mod's own kinds, with ItemPredicate.register. The game
 * reads such a predicate as the component predicate universalcraft:forge_item, which T21Data writes in place of the
 * old form; it asks the mod's deserializer for the predicate when first tested, so data may load before the mod's
 * registration.
 */
public class T23ItemPredicate {
    private static final Map<Identifier, Function<JsonObject, ? extends T23ItemPredicate>> KINDS = new ConcurrentHashMap<>();
    public static final T23ItemPredicate ANY = new T23ItemPredicate();

    static {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_PREDICATE_TYPE,
                Identifier.fromNamespaceAndPath("universalcraft", "forge_item"),
                new DataComponentPredicate.ConcreteType<>(Forge.CODEC));
    }

    @SuppressWarnings("unchecked")
    public static void register(Identifier id, Function<?, ?> kind) {
        KINDS.put(id, (Function<JsonObject, ? extends T23ItemPredicate>) kind);
    }

    public boolean test(ItemStack stack) {
        return true;
    }

    public JsonElement serializeToJson() {
        return JsonNull.INSTANCE;
    }

    /** The old JSON of one such predicate. */
    private static final class Forge implements DataComponentPredicate {
        static final Codec<Forge> CODEC = ExtraCodecs.JSON.xmap(Forge::new, f -> f.json);
        private final JsonElement json;
        private T23ItemPredicate made;

        private Forge(JsonElement json) {
            this.json = json;
        }

        @Override
        public boolean matches(DataComponentGetter getter) {
            if (!(getter instanceof ItemStack stack)) return false;
            if (made == null) {
                Identifier type = Identifier.parse(json.getAsJsonObject().get("type").getAsString());
                Function<JsonObject, ? extends T23ItemPredicate> kind = KINDS.get(type);
                if (kind == null) throw new IllegalStateException("No mod registered the item predicate type " + type);
                made = kind.apply(json.getAsJsonObject());
            }
            return made.test(stack);
        }
    }
}
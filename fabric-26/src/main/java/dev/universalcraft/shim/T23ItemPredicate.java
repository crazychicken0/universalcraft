package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.predicates.DataComponentPredicate;
import net.minecraft.advancements.predicates.DataComponentMatchers;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.triggers.ConsumeItemTrigger;
import net.minecraft.advancements.triggers.FilledBucketTrigger;
import net.minecraft.advancements.triggers.FishingRodHookedTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.Optional;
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
    private static final DataComponentPredicate.Type<Forge> FORGE_TYPE = new DataComponentPredicate.ConcreteType<>(Forge.CODEC);
    private final net.minecraft.advancements.predicates.ItemPredicate universalcraft$vanilla;

    public T23ItemPredicate() {
        this.universalcraft$vanilla = null;
    }

    private T23ItemPredicate(net.minecraft.advancements.predicates.ItemPredicate vanilla) {
        this.universalcraft$vanilla = vanilla;
    }

    /** ItemPredicate.Builder.build now returns the final vanilla record, while old Forge APIs return their base type. */
    public static T23ItemPredicate build(net.minecraft.advancements.predicates.ItemPredicate.Builder builder) {
        return new T23ItemPredicate(builder.build());
    }

    /** The 1.20 criterion factory now stores the newer record inside its optional item predicate. */
    public static ConsumeItemTrigger.TriggerInstance usedItem(T23ItemPredicate predicate) {
        return new ConsumeItemTrigger.TriggerInstance(Optional.empty(), Optional.of(predicate.universalcraft$asVanilla()));
    }

    public static FilledBucketTrigger.TriggerInstance filledBucket(T23ItemPredicate predicate) {
        return new FilledBucketTrigger.TriggerInstance(Optional.empty(), Optional.of(predicate.universalcraft$asVanilla()));
    }

    public static FishingRodHookedTrigger.TriggerInstance fishedItem(T23ItemPredicate rod,
            net.minecraft.advancements.predicates.entity.EntityPredicate entity, T23ItemPredicate item) {
        return new FishingRodHookedTrigger.TriggerInstance(Optional.empty(),
                Optional.ofNullable(rod).map(T23ItemPredicate::universalcraft$asVanilla),
                net.minecraft.advancements.predicates.entity.EntityPredicate.wrap(Optional.ofNullable(entity)),
                Optional.ofNullable(item).map(T23ItemPredicate::universalcraft$asVanilla));
    }

    private net.minecraft.advancements.predicates.ItemPredicate universalcraft$asVanilla() {
        if (universalcraft$vanilla != null) return universalcraft$vanilla;
        if (getClass() == T23ItemPredicate.class) {
            return new net.minecraft.advancements.predicates.ItemPredicate(Optional.empty(), MinMaxBounds.Ints.ANY,
                    DataComponentMatchers.ANY);
        }
        DataComponentMatchers components = new DataComponentMatchers(DataComponentExactPredicate.EMPTY,
                Map.of(FORGE_TYPE, new Forge(serializeToJson())));
        return new net.minecraft.advancements.predicates.ItemPredicate(Optional.empty(), MinMaxBounds.Ints.ANY, components);
    }

    static {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_PREDICATE_TYPE,
                Identifier.fromNamespaceAndPath("universalcraft", "forge_item"),
                FORGE_TYPE);
    }

    @SuppressWarnings("unchecked")
    public static void register(Identifier id, Function<?, ?> kind) {
        KINDS.put(id, (Function<JsonObject, ? extends T23ItemPredicate>) kind);
    }

    public boolean test(ItemStack stack) {
        return universalcraft$vanilla == null || universalcraft$vanilla.test(stack);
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

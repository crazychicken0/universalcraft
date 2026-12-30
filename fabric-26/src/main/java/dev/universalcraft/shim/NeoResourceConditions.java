package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.Identifier;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

/** Adapts Moonlight's registered NeoForge conditions to the target loader's resource-condition API. */
public final class NeoResourceConditions {
    private NeoResourceConditions() { }

    public static void registerSimple(Identifier id, Predicate<String> predicate) {
        if (FabricLoader.getInstance().isModLoaded("fabric-resource-conditions-api-v1")) Conditions.register(id, predicate);
    }

    /** Kept nested so the optional Fabric API is linked only when it is installed. */
    private static final class Conditions {
        private static void register(Identifier id, Predicate<String> predicate) {
            AtomicReference<ResourceConditionType<Simple>> typeRef = new AtomicReference<>();
            ResourceConditionType<Simple> type = ResourceConditionType.create(id,
                    RecordCodecBuilder.mapCodec(instance -> instance.group(
                            Codec.STRING.fieldOf(id.getPath()).forGetter(Simple::value))
                            .apply(instance, value -> new Simple(typeRef.get(), predicate, value))));
            typeRef.set(type);
            ResourceConditions.register(type);
        }
    }

    private record Simple(ResourceConditionType<Simple> type, Predicate<String> predicate, String value)
            implements ResourceCondition {
        @Override public ResourceConditionType<?> getType() { return type; }
        @Override public boolean test(HolderGetter.Provider lookup) { return predicate.test(value); }
    }
}

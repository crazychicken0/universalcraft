package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Lifecycle;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.TagKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NeoDataMapsTest {
    @BeforeAll
    static void game() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void clear() {
        NeoDataMaps.clear();
    }

    private static Resource file(String text) {
        return new Resource(null, () -> new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8))) {
            @Override public String sourcePackId() { return "example"; }
        };
    }

    record Fuel(int burnTime) { }

    @Test
    void itemMapsAreDecodedByTypeAndClearedWhenADataPackIsRemoved() {
        ResourceKey<Registry<String>> key = ResourceKey.createRegistryKey(ResourceLocation.parse("minecraft:item"));
        var items = new MappedRegistry<>(key, Lifecycle.stable());
        var cake = Registry.registerForHolder(items, ResourceLocation.parse("example:cake"), "cake");
        items.freeze();
        var registries = new RegistryAccess.ImmutableRegistryAccess(List.of(items));
        Codec<Fuel> codec = Codec.INT.fieldOf("burn_time").codec().xmap(Fuel::new, Fuel::burnTime);
        var special = new NeoDataMaps.Definition(new Object(), key, ResourceLocation.parse("example:special"), codec);
        var regular = new NeoDataMaps.Definition(new Object(), key, ResourceLocation.parse("example:regular"), codec);
        var types = List.of(special, regular);
        NeoDataMaps.load(types, registries, id -> id.toString().equals("example:data_maps/item/special.json")
                ? List.of(file("""
                    {"values":{"example:cake":{"burn_time":3200}}}
                    """)) : List.of());

        assertEquals(new Fuel(3200), NeoDataMaps.getData(cake, special.type()));
        assertNull(NeoDataMaps.getData(cake, regular.type()));
        assertNull(NeoDataMaps.getData(Holder.direct("cake"), special.type()));
        NeoDataMaps.load(types, registries, id -> List.of());
        assertNull(NeoDataMaps.getData(cake, special.type()));
    }

    @Test
    void tagsExpandBeforeHigherPacksOverrideRemoveOrReplaceValues() {
        ResourceKey<Registry<String>> key = ResourceKey.createRegistryKey(ResourceLocation.parse("example:plants"));
        var plants = new MappedRegistry<>(key, Lifecycle.stable());
        var a = Registry.registerForHolder(plants, ResourceLocation.parse("example:a"), "a");
        var b = Registry.registerForHolder(plants, ResourceLocation.parse("example:b"), "b");
        plants.bindTag(TagKey.create(key, ResourceLocation.parse("example:all")), List.of(a, b));
        plants.freeze();
        var registries = new RegistryAccess.ImmutableRegistryAccess(List.of(plants));
        var type = new NeoDataMaps.Definition(new Object(), key, ResourceLocation.parse("example:prices"), Codec.INT);
        assertEquals("example:data_maps/example/plants/prices.json", type.file().toString());
        Resource base = file("""
                {"values":{"#example:all":5}}
                """);
        NeoDataMaps.load(List.of(type), registries, id -> List.of(base));
        assertEquals(5, NeoDataMaps.getData(a, type.type()));
        assertEquals(5, NeoDataMaps.getData(b, type.type()));
        NeoDataMaps.load(List.of(type), registries, id -> List.of(base, file("""
                {"values":{"example:a":{"value":7,"replace":true}},"remove":["example:b"]}
                """)));
        assertEquals(7, NeoDataMaps.getData(a, type.type()));
        assertNull(NeoDataMaps.getData(b, type.type()));
        // A malformed replacement cannot discard the lower pack's valid entries.
        NeoDataMaps.load(List.of(type), registries, id -> List.of(base, file("""
                {"replace":true,"values":{"example:a":1,"example:b":"invalid"}}
                """)));
        assertEquals(5, NeoDataMaps.getData(a, type.type()));
        assertEquals(5, NeoDataMaps.getData(b, type.type()));
        NeoDataMaps.load(List.of(type), registries, id -> List.of(base, file("""
                {"replace":true,"values":{"example:b":9}}
                """)));
        assertNull(NeoDataMaps.getData(a, type.type()));
        assertEquals(9, NeoDataMaps.getData(b, type.type()));
        NeoDataMaps.clear();
        assertNull(NeoDataMaps.getData(b, type.type()));
    }
}

package dev.universalcraft.shim;

import com.mojang.serialization.Lifecycle;
import net.minecraft.SharedConstants;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ForgeRegistryFreezeTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath("test", name);
    }

    @Test
    void bothFreezePathsBindLateEntriesAndKeepReloadedTags() {
        for (boolean direct : List.of(false, true)) {
            ResourceKey<Registry<String>> key = ResourceKey.createRegistryKey(id("fluids"));
            var registry = new MappedRegistry<>(key, Lifecycle.stable());
            var first = registry.register(ResourceKey.create(key, id("first")), "first", RegistrationInfo.BUILT_IN);
            TagKey<String> old = TagKey.create(key, id("initial"));
            TagKey<String> active = TagKey.create(key, id("reloaded"));
            registry.bindTags(Map.of(old, List.of(first)));
            registry.freeze();
            registry.prepareTagReload(new TagLoader.LoadResult<>(key, Map.of(active, List.of(first)))).apply();
            var set = registry.get(active).orElseThrow();

            Forge50Calls.unfreeze(registry);
            var late = registry.register(ResourceKey.create(key, id("late")), "late", RegistrationInfo.BUILT_IN);
            // A listener that threw before calling the shim leaves the subsequent vanilla freeze to the mixin.
            if (direct) Forge50Calls.closeReopened(registry, registry::freeze);
            else Forge50Calls.freeze(registry);

            assertSame(registry, registry.freeze());
            assertEquals("late", late.value());
            assertTrue(late.tags().findAny().isEmpty());
            assertTrue(first.is(active));
            assertFalse(first.is(old));
            assertSame(set, registry.get(active).orElseThrow());
            assertTrue(registry.get(old).isEmpty());
            assertThrows(IllegalStateException.class, () -> registry.register(ResourceKey.create(key, id("other")),
                    "other", RegistrationInfo.BUILT_IN));
        }
    }

    @Test
    void vanillaValidationStillRejectsUnboundHolders() {
        ResourceKey<Registry<String>> key = ResourceKey.createRegistryKey(id("invalid"));
        var registry = new MappedRegistry<>(key, Lifecycle.stable());
        registry.freeze();
        Forge50Calls.unfreeze(registry);
        registry.createRegistrationLookup().get(ResourceKey.create(key, id("missing")));
        var failure = assertThrows(IllegalStateException.class, () -> Forge50Calls.freeze(registry));
        assertTrue(failure.getMessage().contains("test:missing"), failure::getMessage);
    }
}

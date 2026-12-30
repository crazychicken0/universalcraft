package dev.universalcraft.forge;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class ForgeRegistrationTest {
    @Test
    void anExistingAliasReturnsItsCanonicalValueBeforeRegisteringAnother() {
        ResourceKey<Registry<Object>> registryKey = ResourceKey.createRegistryKey(ResourceLocation.parse("test:things"));
        ResourceLocation canonical = ResourceLocation.parse("minecraft:bamboo_bookshelf");
        ResourceLocation alias = ResourceLocation.parse("quark:bamboo_bookshelf");
        Object vanilla = new Object();
        ResourceKey<Object> canonicalKey = ResourceKey.create(registryKey, canonical);
        Registry<Object> registry = (Registry<Object>) Proxy.newProxyInstance(Registry.class.getClassLoader(),
                new Class<?>[]{Registry.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "key" -> registryKey;
                    case "containsKey" -> canonical.equals(args[0]) || alias.equals(args[0]);
                    case "getValue" -> canonical.equals(args[0]) || alias.equals(args[0]) ? vanilla : null;
                    case "getResourceKey" -> args[0] == vanilla ? Optional.of(canonicalKey) : Optional.empty();
                    default -> throw new UnsupportedOperationException(method.toString());
                });

        assertSame(vanilla, ForgeRegistration.registeredAlias(registry, alias));
        assertNull(ForgeRegistration.registeredAlias(registry, canonical));
        assertNull(ForgeRegistration.registeredAlias(registry, ResourceLocation.parse("quark:missing")));
    }
}

package dev.universalcraft.shim;

import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.enchantment.Enchantment;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * 1.20.1's static registries that are something else today (rules/tinkers7.rules):
 * <ul>
 * <li>BuiltInRegistries.POTION was a DefaultedRegistry whose default was the "minecraft:empty" potion; today it is a
 * plain registry and "no potion" is the absence of one. The stand-in answers the defaulted methods as 1.20.1 did, with
 * WorldMore's no-potion value for "minecraft:empty" (the same one the potion item rules use), and everything else from
 * the real registry.</li>
 * <li>BuiltInRegistries.ENCHANTMENT is gone since 1.21: enchantments are data, in the registries of the world. The
 * stand-in answers from the registries of the running game (WorldRegistries.current), or else from those of the data
 * being loaded, and throws, as WorldMore.enchantment does, when there are none.</li>
 * </ul>
 * Both are stand-ins and not the registries themselves, so the registry of registries is told their names (see
 * T7RegistryKeyMixin), as code like Mantle's RegistryLoadable asks it for them when its classes load.
 */
public final class T7Registries {
    private T7Registries() { }

    /** What the registry of registries answers for a stand-in. */
    public interface Named {
        ResourceKey<?> universalcraft$key();
    }

    private static volatile RegistryAccess loading;
    private static volatile DefaultedRegistry<Potion> potions;
    private static volatile Registry<Enchantment> enchantments;

    /** The registries of the server data being loaded (from AddReloadListenerEvent; see Tinkers7Bootstrap). */
    public static void loading(RegistryAccess access) {
        loading = access;
    }

    public static final ResourceLocation EMPTY_POTION = ResourceLocation.withDefaultNamespace("empty");

    /** get= of the POTION field rule: the real registry, as the defaulted one 1.20.1 had. */
    @SuppressWarnings("unchecked")
    public static DefaultedRegistry potions(Registry real) {
        DefaultedRegistry<Potion> p = potions;
        if (p == null) potions = p = (DefaultedRegistry<Potion>) standIn(DefaultedRegistry.class, Registries.POTION, () -> real, true);
        return p;
    }

    /** BuiltInRegistries.ENCHANTMENT. */
    @SuppressWarnings("unchecked")
    public static Registry enchantments() {
        Registry<Enchantment> e = enchantments;
        if (e == null) enchantments = e = (Registry<Enchantment>) standIn(Registry.class, Registries.ENCHANTMENT, T7Registries::enchantmentRegistry, false);
        return e;
    }

    private static Registry<?> enchantmentRegistry() {
        Optional<? extends Registry<?>> now = WorldRegistries.current().lookup(Registries.ENCHANTMENT);
        if (now.isPresent()) return now.get();
        RegistryAccess l = loading;
        if (l != null) {
            Optional<? extends Registry<?>> data = l.lookup(Registries.ENCHANTMENT);
            if (data.isPresent()) return data.get();
        }
        throw new IllegalStateException("Enchantments are only known while a world is loaded, since Minecraft 1.21");
    }

    private static Object standIn(Class<?> type, ResourceKey<?> key, Supplier<Registry<?>> real, boolean defaulted) {
        InvocationHandler h = new Handler(key, real, defaulted);
        return Proxy.newProxyInstance(T7Registries.class.getClassLoader(), new Class<?>[] {type, Named.class}, h);
    }

    private record Handler(ResourceKey<?> key, Supplier<Registry<?>> real, boolean defaulted) implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method m, Object[] args) throws Throwable {
            String name = m.getName();
            int n = args == null ? 0 : args.length;
            if (m.getDeclaringClass() == Object.class) {
                return switch (name) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> "UniversalCraft stand-in for " + key.location();
                };
            }
            if (m.getDeclaringClass() == Named.class) return key;
            // 1.20.5 renamed this one, and data and code of 1.20.1 still ask for it by the old name.
            if (n == 1 && key.equals(Registries.ENCHANTMENT) && ResourceLocation.withDefaultNamespace("sweeping").equals(args[0])) {
                args = new Object[] {ResourceLocation.withDefaultNamespace("sweeping_edge")};
            }
            if (defaulted) {
                Object none = WorldMore.noPotion();
                if (name.equals("getDefaultKey") && n == 0) return EMPTY_POTION;
                if (n == 1 && args[0] == none) {
                    // The empty potion is no entry of today's registry.
                    if (m.getReturnType() == ResourceLocation.class) return EMPTY_POTION;
                    if (m.getReturnType() == Optional.class) return Optional.empty();
                }
                if (n == 1 && args[0] instanceof ResourceLocation id && id.equals(EMPTY_POTION) && m.getReturnType() == Object.class) return none;
            }
            // Mods name enchantments before any world exists; the stand-in they got then still knows its key.
            if (n == 1 && key.equals(Registries.ENCHANTMENT)) {
                var early = WorldMore.laterKey(args[0]);
                if (early != null && name.equals("getKey")) return early.location();
                if (early != null && name.equals("getResourceKey")) return Optional.of(early);
            }
            Registry<?> target;
            try {
                target = real.get();
            } catch (IllegalStateException unavailable) {
                if (key.equals(Registries.ENCHANTMENT) && n == 1) {
                    ResourceKey<Enchantment> enchantmentKey = null;
                    if (args[0] instanceof ResourceLocation id) enchantmentKey = ResourceKey.create(Registries.ENCHANTMENT, id);
                    if (args[0] instanceof ResourceKey<?> registryKey && registryKey.isFor(Registries.ENCHANTMENT)) {
                        enchantmentKey = ResourceKey.create(Registries.ENCHANTMENT, registryKey.location());
                    }
                    if (enchantmentKey != null) {
                        Enchantment enchantment = WorldMore.enchantment(enchantmentKey);
                        if (name.equals("getValue")) return enchantment;
                        if (name.equals("getOptional")) return Optional.of(enchantment);
                    }
                }
                throw unavailable;
            }
            Object result = call(target, m, args);
            if (defaulted && result == null && m.getDeclaringClass() == DefaultedRegistry.class) {
                // 1.20.1's defaulted answers: the default key for an unknown value, the empty potion for an unknown key or id.
                return m.getReturnType() == ResourceLocation.class ? EMPTY_POTION : WorldMore.noPotion();
            }
            return result;
        }

        private static Object call(Object target, Method m, Object[] args) throws Throwable {
            Method on = m;
            if (!m.getDeclaringClass().isInstance(target)) on = target.getClass().getMethod(m.getName(), m.getParameterTypes());
            try {
                return on.invoke(target, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        }
    }

    /** The name the registry of registries gives a stand-in, or null for anything else. */
    public static ResourceLocation keyOf(Object value) {
        return value instanceof Named n ? n.universalcraft$key().location() : null;
    }

    static Registry<Potion> realPotions() {
        return BuiltInRegistries.POTION;
    }
}

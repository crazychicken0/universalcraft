package dev.universalcraft.legacy.forge.fml.common.registry;

import dev.universalcraft.legacy.Legacy;
import dev.universalcraft.legacy.LegacyMount;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;

import java.lang.reflect.Constructor;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EntityRegistry {
    private static final Map<Class<? extends LegacyMount>, EntityType<LegacyMount>> MOUNTS = new LinkedHashMap<>();

    public static void registerModEntity(Identifier id, Class<?> type, String name, int number, Object mod, int range, int frequency, boolean velocity) {
        if (!LegacyMount.class.isAssignableFrom(type)) {
            Legacy.unsupported("entities: " + id);
            return;
        }
        Class<? extends LegacyMount> seat = type.asSubclass(LegacyMount.class);
        Constructor<? extends LegacyMount> constructor;
        try {
            constructor = seat.getConstructor(Level.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException("Missing world constructor for " + id, e);
        }
        var builder = EntityType.Builder.<LegacyMount>of((registered, level) -> {
            try {
                return constructor.newInstance(level);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot spawn " + id, e);
            }
        }, MobCategory.MISC).sized(LegacyMount.SIZE, LegacyMount.SIZE).noSummon().noLootTable()
                .clientTrackingRange(Math.max(1, Math.ceilDiv(range, 16))).updateInterval(Math.max(1, frequency));
        if (!velocity) builder.dontTrackDeltas();
        var key = ResourceKey.create(Registries.ENTITY_TYPE, id);
        EntityType<LegacyMount> mount = builder.build(key);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, key, mount);
        MOUNTS.put(seat, mount);
    }

    public static EntityType<LegacyMount> mountType(Class<? extends LegacyMount> seat) {
        EntityType<LegacyMount> type = MOUNTS.get(seat);
        if (type == null) throw new IllegalStateException("Unregistered legacy mount " + seat.getName());
        return type;
    }

    public static List<EntityType<LegacyMount>> mounts() {
        return List.copyOf(MOUNTS.values());
    }
}

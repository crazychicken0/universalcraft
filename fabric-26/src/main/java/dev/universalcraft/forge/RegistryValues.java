package dev.universalcraft.forge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.universalcraft.shim.OldRecipeSerializer;
import dev.universalcraft.shim.T15Serializers;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * tinkers15, the copy for 26.4 (see the 1.21.10 copy): recipe serializers of mods made before 1.20.2 are
 * {@link OldRecipeSerializer}s, which the game's registry cannot hold, so it holds their RecipeSerializer records
 * ({@link T15Serializers}) and mods get their own objects back. Entries of other registries pass as they are.
 */
public final class RegistryValues {
    private static final Map<Object, Object> LEGACY_WORLDGEN_TYPES = Collections.synchronizedMap(new IdentityHashMap<>());

    private RegistryValues() { }

    @SuppressWarnings("rawtypes")
    public static Object toGame(Registry<?> registry, Object value) {
        if (value instanceof dev.universalcraft.shim.NeoRecipeSerializer<?> neo && registry.key().equals(Registries.RECIPE_SERIALIZER)) {
            return dev.universalcraft.shim.NeoRecipes.toGame(neo);
        }
        // mantle27: old argument type infos are held as the serializable argument type made for them
        if (value instanceof dev.universalcraft.shim.M27ArgumentTypeInfo<?, ?> info) return dev.universalcraft.shim.M27Arguments.typeOf(info);
        if (value instanceof dev.universalcraft.shim.C27PlacementType<?> type) return dev.universalcraft.shim.C27PlacementType.toGame(type); // client27
        if (value instanceof dev.universalcraft.shim.NeoPlacementType<?> type) return type.codec();
        if (registry.key().equals(Registries.STRUCTURE_TYPE)) {
            if (value instanceof net.minecraft.world.level.levelgen.structure.StructureType<?>) return value;
            Object codec = value instanceof MapCodec<?> ? value : worldgenCodec(value);
            Object gameType = (net.minecraft.world.level.levelgen.structure.StructureType<?>) () -> (MapCodec) codec;
            LEGACY_WORLDGEN_TYPES.put(gameType, value);
            return gameType;
        }
        if (isWorldgenTypeRegistry(registry) && !registry.key().equals(Registries.STRUCTURE_TYPE) && !(value instanceof MapCodec<?>)) {
            Object codec = worldgenCodec(value);
            LEGACY_WORLDGEN_TYPES.put(codec, value);
            return codec;
        }
        return value instanceof OldRecipeSerializer old && registry.key().equals(Registries.RECIPE_SERIALIZER) ? T15Serializers.toGame(old) : value;
    }

    @SuppressWarnings("rawtypes")
    public static Object toMod(Registry<?> registry, Object value) {
        if (isWorldgenTypeRegistry(registry)) {
            Object legacy = LEGACY_WORLDGEN_TYPES.get(value);
            if (legacy != null) return legacy;
        }
        if (value instanceof net.minecraft.commands.arguments.SerializableArgument.Type<?> type) { // mantle27
            Object info = dev.universalcraft.shim.M27Arguments.infoOf(type);
            if (info != null) return info;
        }
        if (value instanceof RecipeSerializer<?> game && dev.universalcraft.shim.NeoRecipes.isMods(game)) return dev.universalcraft.shim.NeoRecipes.toMod(game);
        return value instanceof RecipeSerializer game && T15Serializers.isOld(game) ? T15Serializers.toOld(game) : value;
    }

    private static boolean isWorldgenTypeRegistry(Registry<?> registry) {
        return registry.key().equals(Registries.STRUCTURE_TYPE) || registry.key().equals(Registries.STRUCTURE_PLACEMENT)
                || registry.key().equals(Registries.STRUCTURE_PROCESSOR);
    }

    /** 1.21.1's worldgen type interfaces exposed Codec; the 26.4 registries hold the MapCodec itself. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object worldgenCodec(Object type) {
        try {
            java.lang.reflect.Method getter = type.getClass().getMethod("codec");
            getter.setAccessible(true);
            Object codec = getter.invoke(type);
            if (codec instanceof MapCodec<?>) return codec;
            if (codec instanceof Codec<?> value) return dev.universalcraft.shim.W26World.map((Codec) value);
            throw new IllegalStateException("Legacy worldgen type returned no codec: " + type.getClass().getName());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot read legacy worldgen type codec from " + type.getClass().getName(), e);
        }
    }
}

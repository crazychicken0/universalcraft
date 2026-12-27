package dev.universalcraft.forge;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * tinkers17: Forge's registry of entity data serializers, forge:entity_data_serializers (ForgeRegistries.Keys
 * .ENTITY_DATA_SERIALIZERS). The game keeps serializers in a plain id map (EntityDataSerializers.registerSerializer),
 * where a serializer's network id is its place in the order of registration. Forge put mod serializers in this
 * registry and gave them ids after the game's; here each entry registered is also added to the game's map, in the
 * order the register event fills the registry, which is the same on the server and on a client with the same mods
 * (ForgeBootstrap posts the event for it after the loot modifier serializers). The game's own serializers are not in
 * the registry (mods only register their own).
 */
public final class ForgeDataSerializers {
    public static final ResourceKey<Registry<EntityDataSerializer<?>>> KEY =
        ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("forge", "entity_data_serializers"));

    private static MappedRegistry<EntityDataSerializer<?>> registry;

    private ForgeDataSerializers() { }

    public static synchronized Registry<EntityDataSerializer<?>> registry() {
        if (registry == null) registry = new Serializers();
        return registry;
    }

    private static final class Serializers extends MappedRegistry<EntityDataSerializer<?>> {
        Serializers() {
            super(KEY, Lifecycle.stable());
        }

        @Override
        public Holder.Reference<EntityDataSerializer<?>> register(ResourceKey<EntityDataSerializer<?>> key, EntityDataSerializer<?> value, RegistrationInfo info) {
            Holder.Reference<EntityDataSerializer<?>> holder = super.register(key, value, info);
            EntityDataSerializers.registerSerializer(value);
            return holder;
        }
    }
}

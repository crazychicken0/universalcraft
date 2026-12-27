package dev.universalcraft.forge;

import dev.universalcraft.forge.mixin11.T11SpawnPlacementsAccess;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * tinkers11: Forge's mod-bus events that follow registration (Forge posts them once every registry is filled):
 * EntityAttributeCreationEvent, then EntityAttributeModificationEvent, then SpawnPlacementRegisterEvent. Their results go
 * to Fabric API's default attribute registry and to the game's SpawnPlacements. Also the finalizeSpawn hook that
 * forge.mixin11 puts where the game calls Mob.finalizeSpawn (Forge's ForgeEventFactory.onFinalizeSpawn).
 */
public final class Tinkers11Events {
    private Tinkers11Events() { }

    /** Called by ForgeBootstrap after the register events, before common setup. */
    static void afterRegister() {
        Map<EntityType<? extends LivingEntity>, AttributeSupplier> created = new LinkedHashMap<>();
        ForgeMods.post(mod -> new EntityAttributeCreationEvent(created));
        created.forEach(FabricDefaultAttributeRegistry::register);

        List<EntityType<? extends LivingEntity>> types = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) if (DefaultAttributes.hasSupplier(type)) types.add(living(type));
        List<EntityType<? extends LivingEntity>> fixed = List.copyOf(types);
        Map<EntityType<? extends LivingEntity>, Map<Holder<Attribute>, Double>> added = new LinkedHashMap<>();
        ForgeMods.post(mod -> new EntityAttributeModificationEvent(added, fixed));
        added.forEach((type, more) -> FabricDefaultAttributeRegistry.register(type, modified(type, more)));

        Map<EntityType<?>, SpawnPlacementRegisterEvent.Merged<?>> placements = new LinkedHashMap<>();
        Map<EntityType<?>, SpawnPlacements.Data> game = T11SpawnPlacementsAccess.universalcraft$data();
        game.forEach((type, data) -> placements.put(type, new SpawnPlacementRegisterEvent.Merged<>(data.predicate(), data.placement(), data.heightMap(), false)));
        ForgeMods.post(mod -> new SpawnPlacementRegisterEvent(placements));
        placements.forEach((type, merged) -> {
            if (!merged.changed()) return;
            game.remove(type);
            T11SpawnPlacementsAccess.universalcraft$register(mob(type), merged.placement(), merged.heightmap(), cast(merged.build()));
        });
    }

    /** The type's default attributes (if any) with the added base values put over them. */
    static AttributeSupplier.Builder modified(EntityType<? extends LivingEntity> type, Map<Holder<Attribute>, Double> more) {
        AttributeSupplier.Builder builder = AttributeSupplier.builder();
        if (DefaultAttributes.hasSupplier(type)) {
            AttributeSupplier old = DefaultAttributes.getSupplier(type);
            BuiltInRegistries.ATTRIBUTE.listElements().forEach(attribute -> {
                if (old.hasAttribute(attribute)) builder.add(attribute, old.getBaseValue(attribute));
            });
        }
        more.forEach(builder::add);
        return builder;
    }

    /**
     * ForgeEventFactory.onFinalizeSpawn: posts FinalizeSpawn and, unless a listener cancels it, calls finalizeSpawn with
     * what the listeners left; when cancelled the caller gets null group data.
     */
    public static SpawnGroupData finalizeSpawn(Mob mob, ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData data) {
        MobSpawnEvent.FinalizeSpawn event = new MobSpawnEvent.FinalizeSpawn(mob, level, mob.getX(), mob.getY(), mob.getZ(), difficulty, reason, data, null);
        if (MinecraftForge.EVENT_BUS.post(event)) return null;
        return mob.finalizeSpawn(level, event.getDifficulty(), event.getSpawnType(), event.getSpawnData());
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends LivingEntity> living(EntityType<?> type) { return (EntityType<? extends LivingEntity>) type; }

    @SuppressWarnings("unchecked")
    private static EntityType<Mob> mob(EntityType<?> type) { return (EntityType<Mob>) type; }

    @SuppressWarnings("unchecked")
    private static SpawnPlacements.SpawnPredicate<Mob> cast(SpawnPlacements.SpawnPredicate<?> p) { return (SpawnPlacements.SpawnPredicate<Mob>) p; }
}

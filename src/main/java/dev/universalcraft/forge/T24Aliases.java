package dev.universalcraft.forge;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * tinkers24: ids the game renamed, so that data and code written with the old ones still find the thing. Attributes lost
 * their "generic.", "player." and "zombie." prefixes in 1.21.2.
 */
public final class T24Aliases implements ModInitializer {
    private static final List<String> GENERIC = List.of("armor", "armor_toughness", "attack_damage", "attack_knockback",
            "attack_speed", "burning_time", "explosion_knockback_resistance", "fall_damage_multiplier", "flying_speed",
            "follow_range", "gravity", "jump_strength", "knockback_resistance", "luck", "max_absorption", "max_health",
            "movement_efficiency", "movement_speed", "oxygen_bonus", "safe_fall_distance", "scale", "step_height",
            "water_movement_efficiency");
    private static final List<String> PLAYER = List.of("block_break_speed", "block_interaction_range",
            "entity_interaction_range", "mining_efficiency", "sneaking_speed", "submerged_mining_speed", "sweeping_damage_ratio");

    @Override
    public void onInitialize() {
        for (String name : GENERIC) attribute("generic." + name, name);
        for (String name : PLAYER) attribute("player." + name, name);
        attribute("zombie.spawn_reinforcements", "spawn_reinforcements");
    }

    private static void attribute(String old, String now) {
        ((net.fabricmc.fabric.api.event.registry.FabricRegistry) BuiltInRegistries.ATTRIBUTE).addAlias(ResourceLocation.withDefaultNamespace(old), ResourceLocation.withDefaultNamespace(now));
    }
}
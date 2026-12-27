package net.minecraftforge.event.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.Map;

/**
 * Forge's mod-bus event for giving new living entity types their default attributes. Posted to every converted mod
 * once all registries are filled (tinkers11, ForgeBootstrap); what the mods put goes to Fabric API's default attribute
 * registry. As in Forge, a type the game already gives attributes to cannot be put again.
 */
public class EntityAttributeCreationEvent extends Event implements IModBusEvent {
    private final Map<EntityType<? extends LivingEntity>, AttributeSupplier> map;

    public EntityAttributeCreationEvent(Map<EntityType<? extends LivingEntity>, AttributeSupplier> map) {
        this.map = map;
    }

    public void put(EntityType<? extends LivingEntity> entity, AttributeSupplier attributes) {
        if (DefaultAttributes.hasSupplier(entity)) throw new IllegalStateException("Duplicate DefaultAttributes entry: " + entity);
        map.put(entity, attributes);
    }
}

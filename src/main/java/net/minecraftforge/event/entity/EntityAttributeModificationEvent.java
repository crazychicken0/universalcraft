package net.minecraftforge.event.entity;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Forge's mod-bus event for adding attributes to entity types that already have defaults, posted right after
 * {@link EntityAttributeCreationEvent}. {@link #getTypes} lists every entity type with default attributes at that
 * point (the game's and the newly created ones). Additions are applied after every mod has seen the event
 * (dev.universalcraft.forge.Tinkers11Events): each changed type keeps its base values and gets the added ones.
 */
public class EntityAttributeModificationEvent extends Event implements IModBusEvent {
    private final Map<EntityType<? extends LivingEntity>, Map<Holder<Attribute>, Double>> added;
    private final List<EntityType<? extends LivingEntity>> types;

    public EntityAttributeModificationEvent(Map<EntityType<? extends LivingEntity>, Map<Holder<Attribute>, Double>> added,
                                            List<EntityType<? extends LivingEntity>> types) {
        this.added = added;
        this.types = types;
    }

    public void add(EntityType<? extends LivingEntity> entityType, Attribute attribute, double value) {
        added.computeIfAbsent(entityType, t -> new LinkedHashMap<>()).put(BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute), value);
    }

    public void add(EntityType<? extends LivingEntity> entityType, Attribute attribute) {
        add(entityType, attribute, attribute.getDefaultValue());
    }

    public boolean has(EntityType<? extends LivingEntity> entityType, Attribute attribute) {
        Holder<Attribute> holder = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute);
        Map<Holder<Attribute>, Double> mine = added.get(entityType);
        return (DefaultAttributes.hasSupplier(entityType) && DefaultAttributes.getSupplier(entityType).hasAttribute(holder))
                || (mine != null && mine.containsKey(holder));
    }

    public List<EntityType<? extends LivingEntity>> getTypes() {
        return types;
    }
}

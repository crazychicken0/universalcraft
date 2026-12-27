package dev.universalcraft.forge;

import dev.universalcraft.forge.mixin13.T13RegistryAccess;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * tinkers13: Forge 1.20.1's attributes (ForgeMod). Forge registered them before any mod's entries and gave every living
 * entity them (LivingEntity.createLivingAttributes). Three are the game's own attributes since 1.20.5 and become
 * aliases: their Forge ids name the game's entry in the attribute registry. The other two are registered under their
 * Forge ids with Forge's ranges and defaults, added to every living entity's default attributes, and applied where
 * Forge applied them: swim speed scales the swimming acceleration and the up and down swimming pushes, the step height
 * addition is added to the step height (never below 0).
 */
public final class T13ForgeAttributes {
    public static final String SWIM_SPEED_ID = "swim_speed", STEP_HEIGHT_ID = "step_height_addition";
    /** Forge id to the game attribute that is the same thing. */
    static final Map<String, Holder<Attribute>> ALIASES = new LinkedHashMap<>();
    private static Holder<Attribute> swimSpeed, stepHeight;

    static {
        ALIASES.put("entity_reach", Attributes.ENTITY_INTERACTION_RANGE);
        ALIASES.put("block_reach", Attributes.BLOCK_INTERACTION_RANGE);
        ALIASES.put("entity_gravity", Attributes.GRAVITY);
    }

    private T13ForgeAttributes() { }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("forge", path);
    }

    /** Called by ForgeBootstrap before the mods' register events. Does nothing the second time. */
    public static synchronized void register() {
        if (swimSpeed != null) return;
        swimSpeed = Registry.registerForHolder(BuiltInRegistries.ATTRIBUTE, id(SWIM_SPEED_ID),
                new RangedAttribute("forge.swimSpeed", 1.0, 0.0, 1024.0).setSyncable(true));
        stepHeight = Registry.registerForHolder(BuiltInRegistries.ATTRIBUTE, id(STEP_HEIGHT_ID),
                new RangedAttribute("forge.stepHeight", 0.0, -512.0, 512.0).setSyncable(true));
        @SuppressWarnings("unchecked")
        T13RegistryAccess<Attribute> registry = (T13RegistryAccess<Attribute>) BuiltInRegistries.ATTRIBUTE;
        ALIASES.forEach((path, target) -> alias(registry, id(path), (Holder.Reference<Attribute>) target));
    }

    /** The Forge id finds the game's entry: lookups by id and by key, as Forge's registry aliases did. */
    static <T> void alias(T13RegistryAccess<T> registry, ResourceLocation from, Holder.Reference<T> to) {
        registry.universalcraft$byLocation().putIfAbsent(from, to);
        registry.universalcraft$byKey().putIfAbsent(ResourceKey.create(to.key().registryKey(), from), to);
    }

    public static boolean registered() {
        return swimSpeed != null;
    }

    public static Holder<Attribute> swimSpeed() {
        return swimSpeed;
    }

    public static Holder<Attribute> stepHeight() {
        return stepHeight;
    }

    /** Forge's createLivingAttributes added both; called on the game's builder (T13LivingAttributesMixin). */
    public static void addTo(AttributeSupplier.Builder builder) {
        if (swimSpeed == null) return;
        builder.add(swimSpeed);
        builder.add(stepHeight);
    }

    /**
     * Default attributes built before the attributes existed (the game's own types) get them as well, so that every
     * living entity has them as under Forge. Called by ForgeBootstrap after registration, before the attribute events.
     */
    static void addToBuiltTypes() {
        if (swimSpeed == null) return;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (!DefaultAttributes.hasSupplier(type)) continue;
            AttributeSupplier old = DefaultAttributes.getSupplier(living(type));
            if (old.hasAttribute(swimSpeed) && old.hasAttribute(stepHeight)) continue;
            Map<Holder<Attribute>, Double> more = new LinkedHashMap<>();
            if (!old.hasAttribute(swimSpeed)) more.put(swimSpeed, swimSpeed.value().getDefaultValue());
            if (!old.hasAttribute(stepHeight)) more.put(stepHeight, stepHeight.value().getDefaultValue());
            FabricDefaultAttributeRegistry.register(living(type), Tinkers11Events.modified(living(type), more));
        }
    }

    /** Forge's swim speed of the entity, 1 if it has none. */
    public static double swimSpeed(LivingEntity entity) {
        if (swimSpeed == null) return 1.0;
        AttributeInstance a = entity.getAttribute(swimSpeed);
        return a == null ? 1.0 : a.getValue();
    }

    /** Forge's getStepHeight: the step height plus the addition, at least 0. */
    public static float stepHeight(LivingEntity entity, float step) {
        if (stepHeight == null) return step;
        AttributeInstance a = entity.getAttribute(stepHeight);
        return a == null ? step : Math.max(0f, step + (float) a.getValue());
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends LivingEntity> living(EntityType<?> type) {
        return (EntityType<? extends LivingEntity>) type;
    }
}

package dev.universalcraft.shim;

import dev.universalcraft.forge.T16Hooks;
import dev.universalcraft.forge.mixin20.T20TagEntryAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagEntry;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.Optional;

/** tinkers20: enchantment calls, game events, tag entry getters and leather. */
public final class T20Misc {
    private T20Misc() {
    }

    private static final ContextKeySet PROTECTION = new ContextKeySet.Builder()
            .required(LootContextParams.ENCHANTMENT_LEVEL).required(LootContextParams.ORIGIN)
            .required(LootContextParams.DAMAGE_SOURCE).optional(LootContextParams.THIS_ENTITY).build();

    /**
     * Enchantment.getDamageProtection(level, source): the enchantment's damage_protection effects whose conditions the
     * damage meets. The old call named no victim, so a data pack condition that asks about it throws.
     */
    public static int damageProtection(Enchantment enchantment, int level, DamageSource source) {
        var effects = enchantment.getEffects(EnchantmentEffectComponents.DAMAGE_PROTECTION);
        if (effects.isEmpty()) return 0;
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) throw new IllegalStateException("UniversalCraft: damage protection needs a running server");
        ServerLevel world = source.getEntity() != null && source.getEntity().level() instanceof ServerLevel l ? l : server.overworld();
        Vec3 origin = source.getSourcePosition() != null ? source.getSourcePosition() : Vec3.ZERO;
        LootContext context = new LootContext.Builder(new LootParams.Builder(world)
                .withParameter(LootContextParams.ENCHANTMENT_LEVEL, level)
                .withParameter(LootContextParams.ORIGIN, origin)
                .withParameter(LootContextParams.DAMAGE_SOURCE, source)
                .create(PROTECTION)).create(Optional.empty());
        float total = 0;
        for (ConditionalEffect<EnchantmentValueEffect> effect : effects) {
            if (effect.matches(context)) total = effect.effect().process(level, world.getRandom(), total);
        }
        return (int) total;
    }

    private static Holder<Enchantment> holder(Enchantment enchantment) {
        Holder<Enchantment> holder = T16Hooks.holder(enchantment);
        if (holder == null) throw new IllegalArgumentException("UniversalCraft: no registry entry for the enchantment");
        return holder;
    }

    /** Enchantment.getFullname(level) */
    public static Component fullName(Enchantment enchantment, int level) {
        return Enchantment.getFullname(holder(enchantment), level);
    }

    public static EnchantmentInstance enchantmentInstance(Enchantment enchantment, int level) {
        return new EnchantmentInstance(holder(enchantment), level);
    }

    public static Enchantment instanceEnchantment(EnchantmentInstance instance) {
        return instance.enchantment().value();
    }

    public static int instanceLevel(EnchantmentInstance instance) {
        return instance.level();
    }

    private static Holder<GameEvent> event(GameEvent event) {
        return BuiltInRegistries.GAME_EVENT.wrapAsHolder(event);
    }

    public static void gameEventAt(LevelAccessor level, GameEvent event, Vec3 pos, GameEvent.Context context) {
        level.gameEvent(event(event), pos, context);
    }

    public static void gameEventBlock(LevelAccessor level, GameEvent event, BlockPos pos, GameEvent.Context context) {
        level.gameEvent(event(event), pos, context);
    }

    public static void gameEventEntityBlock(LevelAccessor level, Entity entity, GameEvent event, BlockPos pos) {
        level.gameEvent(entity, event(event), pos);
    }

    public static void gameEventEntityPos(LevelAccessor level, Entity entity, GameEvent event, Vec3 pos) {
        level.gameEvent(entity, event(event), pos);
    }

    /** TagEntry.getId() (Forge) */
    public static ResourceLocation tagEntryId(TagEntry entry) {
        return ((T20TagEntryAccess) entry).universalcraft$id();
    }

    /** TagEntry.isTag() (Forge) */
    public static boolean tagEntryIsTag(TagEntry entry) {
        return ((T20TagEntryAccess) entry).universalcraft$tag();
    }

    /** TagEntry.isRequired() (Forge) */
    public static boolean tagEntryIsRequired(TagEntry entry) {
        return ((T20TagEntryAccess) entry).universalcraft$required();
    }

    /** As {@link #isDyeable}, in a method that then casts to the interface: only the mods' own items pass. */
    public static boolean isDyeableWithCast(Object item) {
        return item instanceof T20Dyeable;
    }

    /** instanceof DyeableLeatherItem: the mod's own items, and the game's leather ones, which no interface marks now. */
    public static boolean isDyeable(Object item) {
        if (item instanceof T20Dyeable) return true;
        return item instanceof Item i && (i == Items.LEATHER_HELMET || i == Items.LEATHER_CHESTPLATE
                || i == Items.LEATHER_LEGGINGS || i == Items.LEATHER_BOOTS || i == Items.LEATHER_HORSE_ARMOR);
    }
}

package dev.universalcraft.shim;

import dev.universalcraft.forge.mixin24.T24EntityAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.ChangeOverTimeBlock;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** tinkers24: entity and random-tick members older mods use that the game has since changed or dropped. */
public final class T24Mobs {
    private T24Mobs() {
    }

    /** Mob.armorDropChances / handDropChances: an array the mod reads and writes, with what it held when handed out. */
    private record Chances(float[] live, float[] seen) {
    }

    private static final Map<Mob, Chances> ARMOR = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Mob, Chances> HANDS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<Creeper> SKULL_DROPPED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    public static float[] armorDropChances(Mob mob) {
        return array(ARMOR, mob, EquipmentSlot.Type.HUMANOID_ARMOR, 4);
    }

    public static float[] handDropChances(Mob mob) {
        return array(HANDS, mob, EquipmentSlot.Type.HAND, 2);
    }

    private static float[] array(Map<Mob, Chances> map, Mob mob, EquipmentSlot.Type type, int size) {
        syncDropChances(mob);
        float[] now = new float[size];
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == type) now[slot.getIndex()] = mob.getDropChances().byEquipment(slot);
        }
        Chances c = map.get(mob);
        if (c == null) map.put(mob, c = new Chances(now.clone(), now.clone()));
        else {
            System.arraycopy(now, 0, c.live, 0, size);
            System.arraycopy(now, 0, c.seen, 0, size);
        }
        return c.live;
    }

    /** Takes what a mod wrote into the arrays into the mob (also T24MobMixin, before the game reads the chances). */
    public static void syncDropChances(Mob mob) {
        sync(ARMOR.get(mob), mob, EquipmentSlot.Type.HUMANOID_ARMOR);
        sync(HANDS.get(mob), mob, EquipmentSlot.Type.HAND);
    }

    private static void sync(Chances c, Mob mob, EquipmentSlot.Type type) {
        if (c == null) return;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != type) continue;
            int i = slot.getIndex();
            if (c.live[i] != c.seen[i]) {
                c.seen[i] = c.live[i];
                mob.setDropChance(slot, c.live[i]);
            }
        }
    }

    public static float getEquipmentDropChance(Mob mob, EquipmentSlot slot) {
        syncDropChances(mob);
        return mob.getDropChances().byEquipment(slot);
    }

    public static EquipmentSlot slotFor(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return equippable == null ? EquipmentSlot.MAINHAND : equippable.slot();
    }

    public static ServerLevel level(Entity entity) {
        return (ServerLevel) entity.level();
    }

    public static DifficultyInstance difficulty(Entity entity) {
        return level(entity).getCurrentDifficultyAt(entity.blockPosition());
    }

    /** The looting level death loot was given before 1.21: the attacker's. */
    public static int looting(DamageSource source, ServerLevel level) {
        if (!(source.getEntity() instanceof LivingEntity killer)) return 0;
        var looting = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING);
        return EnchantmentHelper.getEnchantmentLevel(looting, killer);
    }

    public static boolean canDropMobsSkull(Creeper creeper) {
        return creeper.isPowered() && !SKULL_DROPPED.contains(creeper);
    }

    public static void increaseDroppedSkulls(Creeper creeper) {
        SKULL_DROPPED.add(creeper);
    }

    public static Direction direction(HangingEntity entity) {
        return entity.getDirection();
    }

    public static void handleInsidePortal(Entity entity, BlockPos pos) {
        if (entity.level().getBlockState(pos).getBlock() instanceof Portal portal) entity.setAsInsidePortal(portal, pos);
    }

    public static void checkInsideBlocks(Entity entity) {
        ((T24EntityAccess) entity).universalcraft$applyEffectsFromBlocks();
    }

    /**
     * Projectiles asked this before sending themselves through an end gateway in their own tick. The gateway now takes
     * whatever is inside it (checkInsideBlocks above), so the old second way through it is off.
     */
    public static boolean canEntityTeleport(Entity entity) {
        return false;
    }

    /** ChangeOverTimeBlock.applyChangeOverTime: the next stage, without the random chance. */
    public static void applyChangeOverTime(ChangeOverTimeBlock<?> block, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        block.getNextState(state, level, pos, random).ifPresent(next -> level.setBlockAndUpdate(pos, next));
    }
}
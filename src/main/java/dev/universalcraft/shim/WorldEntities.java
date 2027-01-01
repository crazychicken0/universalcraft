package dev.universalcraft.shim;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Entities, players, their inventory, effects and attributes. */
public final class WorldEntities {
    private WorldEntities() {}

    public static MinecraftServer getServer(Entity e) { return e.level().getServer(); }
    public static MinecraftServer playerServer(ServerPlayer p) { return p.level().getServer(); }
    public static Level world(Entity e) { return e.level(); }
    public static ServerLevel serverLevel(Entity e) { return e.level() instanceof ServerLevel s ? s : null; }

    public static CommandSourceStack commandSource(Entity e) {
        if (e instanceof ServerPlayer p) return p.createCommandSourceStack();
        ServerLevel level = serverLevel(e);
        return new CommandSourceStack(CommandSource.NULL, e.position(), e.getRotationVector(), level,
            e instanceof Player p ? p.getPermissionLevel() : 0, e.getName().getString(), e.getDisplayName(), level == null ? null : level.getServer(), e);
    }

    /** Only players ever had a level above 0. */
    public static boolean hasPermissions(Entity e, int level) { return (e instanceof Player p ? p.getPermissionLevel() : 0) >= level; }
    public static boolean isModelPartShown(Player p, PlayerModelPart part) { return p.isModelPartShown(part); }
    public static boolean hurt(Entity e, DamageSource source, float amount) { return e.hurtOrSimulate(source, amount); }
    public static void setOnFire(Entity e, int seconds) { e.igniteForSeconds(seconds); }
    public static AABB cullingBox(Entity e) { return e.getBoundingBox(); }
    public static Vec3 vec(double x, double y, double z) { return new Vec3(x, y, z); }
    public static double x(Vec3 v) { return v.x; }
    public static double y(Vec3 v) { return v.y; }
    public static double z(Vec3 v) { return v.z; }
    public static boolean canBeCollidedWith(Entity e) { return e.canBeCollidedWith(null); }
    public static float toFloat(double d) { return (float) d; }
    public static double toDouble(float f) { return f; }
    public static boolean startRiding(Entity e, Entity vehicle, boolean force) { return e.startRiding(vehicle, force, true); }
    public static void snapTo(Entity e, double x, double y, double z, float yaw, float pitch) { e.snapTo(x, y, z, yaw, pitch); }
    public static void snapToPos(Entity e, double x, double y, double z) { e.snapTo(x, y, z); }
    public static void snapToVec(Entity e, Vec3 v) { e.snapTo(v); }
    public static void snapToBlock(Entity e, BlockPos pos, float yaw, float pitch) { e.snapTo(pos, yaw, pitch); }


    // Types

    /** The old method did not say why; this is the reason the game itself gives for entities made by code. */
    public static EntitySpawnReason byCode() { return EntitySpawnReason.TRIGGERED; }

    // Effects

    public static Holder<MobEffect> effect(MobEffect e) { return WorldRegistries.holder(BuiltInRegistries.MOB_EFFECT, e); }
    public static MobEffect effectValue(Holder<MobEffect> h) { return h == null ? null : h.value(); }
    public static boolean hasEffect(LivingEntity e, MobEffect m) { return e.hasEffect(effect(m)); }
    public static MobEffectInstance getEffect(LivingEntity e, MobEffect m) { return e.getEffect(effect(m)); }
    public static boolean removeEffect(LivingEntity e, MobEffect m) { return e.removeEffect(effect(m)); }
    public static MobEffectInstance removeEffectNoUpdate(LivingEntity e, MobEffect m) { return e.removeEffectNoUpdate(effect(m)); }
    public static MobEffect instanceEffect(MobEffectInstance i) { return i.getEffect().value(); }
    public static MobEffectInstance newEffect(MobEffect m) { return new MobEffectInstance(effect(m)); }
    public static MobEffectInstance newEffect1(MobEffect m, int time) { return new MobEffectInstance(effect(m), time); }
    public static MobEffectInstance newEffect2(MobEffect m, int time, int level) { return new MobEffectInstance(effect(m), time, level); }
    public static MobEffectInstance newEffect4(MobEffect m, int time, int level, boolean ambient, boolean visible) {
        return new MobEffectInstance(effect(m), time, level, ambient, visible);
    }
    public static MobEffectInstance newEffect5(MobEffect m, int time, int level, boolean ambient, boolean visible, boolean icon) {
        return new MobEffectInstance(effect(m), time, level, ambient, visible, icon);
    }

    public static CompoundTag saveEffect(MobEffectInstance i, CompoundTag tag) {
        if (MobEffectInstance.CODEC.encodeStart(WorldRegistries.ops(), i).getOrThrow() instanceof CompoundTag made) tag.merge(made);
        return tag;
    }

    /** Also reads what 1.20.1 wrote: numeric ids and capitalised names. Null if there is no such effect. */
    public static MobEffectInstance loadEffect(CompoundTag tag) {
        if (tag.contains("id")) return MobEffectInstance.CODEC.parse(WorldRegistries.ops(), tag).result().orElse(null);
        MobEffect m = BuiltInRegistries.MOB_EFFECT.byId(WorldNbt.getInt(tag, "Id") - 1);
        if (m == null) return null;
        boolean visible = !tag.contains("ShowParticles") || WorldNbt.getBoolean(tag, "ShowParticles");
        return new MobEffectInstance(effect(m), WorldNbt.getInt(tag, "Duration"), Math.max(0, WorldNbt.getByte(tag, "Amplifier")),
            WorldNbt.getBoolean(tag, "Ambient"), visible, tag.contains("ShowIcon") ? WorldNbt.getBoolean(tag, "ShowIcon") : visible);
    }

    // Attributes

    public static Holder<Attribute> attribute(Attribute a) { return WorldRegistries.holder(BuiltInRegistries.ATTRIBUTE, a); }
    public static Attribute attributeValue(Holder<Attribute> h) { return h == null ? null : h.value(); }
    public static AttributeInstance getAttribute(LivingEntity e, Attribute a) { return e.getAttribute(attribute(a)); }
    public static double getAttributeValue(LivingEntity e, Attribute a) { return e.getAttributeValue(attribute(a)); }
    public static double getAttributeBase(LivingEntity e, Attribute a) { return e.getAttributeBaseValue(attribute(a)); }
    public static Attribute instanceAttribute(AttributeInstance i) { return i.getAttribute().value(); }
    public static AttributeInstance mapInstance(AttributeMap m, Attribute a) { return m.getInstance(attribute(a)); }
    public static boolean mapHas(AttributeMap m, Attribute a) { return m.hasAttribute(attribute(a)); }
    public static double mapValue(AttributeMap m, Attribute a) { return m.getValue(attribute(a)); }
    public static double mapBaseValue(AttributeMap m, Attribute a) { return m.getBaseValue(attribute(a)); }
    public static AttributeSupplier.Builder addDefault(AttributeSupplier.Builder b, Attribute a) { return b.add(attribute(a)); }
    public static AttributeSupplier.Builder add(AttributeSupplier.Builder b, Attribute a, double value) { return b.add(attribute(a), value); }

    private static final UUID ATTACK_DAMAGE = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");
    private static final UUID ATTACK_SPEED = UUID.fromString("FA233E1C-4180-4865-B01B-BCCE9785ACA3");

    /** Modifiers were told apart by an UUID up to 1.20.6 and are by a name since; the name made here holds the UUID. */
    static ResourceLocation modifierId(UUID id) {
        if (id.equals(ATTACK_DAMAGE)) return Item.BASE_ATTACK_DAMAGE_ID;
        if (id.equals(ATTACK_SPEED)) return Item.BASE_ATTACK_SPEED_ID;
        return ResourceLocation.fromNamespaceAndPath("universalcraft", id.toString());
    }

    public static UUID modifierUuid(AttributeModifier m) {
        ResourceLocation id = m.id();
        if (id.equals(Item.BASE_ATTACK_DAMAGE_ID)) return ATTACK_DAMAGE;
        if (id.equals(Item.BASE_ATTACK_SPEED_ID)) return ATTACK_SPEED;
        if (id.getNamespace().equals("universalcraft")) {
            try { return UUID.fromString(id.getPath()); } catch (IllegalArgumentException e) { /* named by something else */ }
        }
        return UUID.nameUUIDFromBytes(id.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public static AttributeModifier newModifier(UUID id, String name, double amount, AttributeModifier.Operation op) {
        return new AttributeModifier(modifierId(id), amount, op);
    }
    /** Without an id a random one was made, so it is kept random. */
    public static AttributeModifier newRandomModifier(String name, double amount, AttributeModifier.Operation op) {
        return newModifier(UUID.randomUUID(), name, amount, op);
    }
    public static String modifierName(AttributeModifier m) { return m.id().toString(); }
    public static double modifierAmount(AttributeModifier m) { return m.amount(); }
    public static AttributeModifier.Operation modifierOperation(AttributeModifier m) { return m.operation(); }

    private static AttributeModifier find(AttributeInstance i, UUID id) {
        AttributeModifier m = i.getModifier(modifierId(id));
        if (m != null) return m;
        for (AttributeModifier other : i.getModifiers()) if (modifierUuid(other).equals(id)) return other;
        return null;
    }

    public static AttributeModifier getModifier(AttributeInstance i, UUID id) { return find(i, id); }
    public static void removeModifier(AttributeInstance i, UUID id) {
        AttributeModifier m = find(i, id);
        if (m != null) i.removeModifier(m.id());
    }
    public static boolean removePermanentModifier(AttributeInstance i, UUID id) {
        AttributeModifier m = find(i, id);
        return m != null && i.removeModifier(m.id());
    }
    public static boolean hasModifier(AttributeInstance i, AttributeModifier m) { return i.hasModifier(m.id()); }
    public static java.util.Set<AttributeModifier> modifiersOf(AttributeInstance i, AttributeModifier.Operation op) {
        java.util.Set<AttributeModifier> out = new java.util.HashSet<>();
        for (AttributeModifier m : i.getModifiers()) if (m.operation() == op) out.add(m);
        return out;
    }

    // Equipment

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};

    private static List<ItemStack> slots(LivingEntity e, EquipmentSlot... slots) {
        List<ItemStack> out = new T16Living.Equipment(e, slots.length); // tinkers16: remembers the entity (getDamageProtection)
        for (EquipmentSlot s : slots) out.add(e.getItemBySlot(s));
        return out;
    }

    public static Iterable<ItemStack> armorSlots(LivingEntity e) { return slots(e, ARMOR); }
    public static Iterable<ItemStack> handSlots(LivingEntity e) { return slots(e, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND); }
    public static Iterable<ItemStack> allSlots(LivingEntity e) {
        return slots(e, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD);
    }
    /** Of every entity; only living ones have any. */
    public static Iterable<ItemStack> entitySlots(Entity e) { return e instanceof LivingEntity l ? allSlots(l) : List.of(); }
    public static Iterable<ItemStack> entityArmor(Entity e) { return e instanceof LivingEntity l ? armorSlots(l) : List.of(); }
    public static Iterable<ItemStack> entityHands(Entity e) { return e instanceof LivingEntity l ? handSlots(l) : List.of(); }

    /** 1.20.1: tells clients that a tool broke in this slot. */
    public static void broadcastBreak(LivingEntity e, EquipmentSlot slot) { e.onEquippedItemBroken(e.getItemBySlot(slot).getItem(), slot); }
    public static int filterFlag(EquipmentSlot s) { return s.getId(); }

    /** The lists a player's inventory was made of: a view that writes through. */
    private static final class SlotView extends NonNullList<ItemStack> {
        SlotView(Inventory inventory, int first, int size) {
            super(new java.util.AbstractList<>() {
                @Override public ItemStack get(int i) { return inventory.getItem(first + java.util.Objects.checkIndex(i, size)); }
                @Override public int size() { return size; }
                @Override public ItemStack set(int i, ItemStack stack) {
                    ItemStack old = get(i);
                    inventory.setItem(first + i, stack);
                    return old;
                }
            }, ItemStack.EMPTY);
        }
    }

    public static NonNullList<ItemStack> items(Inventory i) { return i.getNonEquipmentItems(); }
    public static NonNullList<ItemStack> armor(Inventory i) { return new SlotView(i, Inventory.INVENTORY_SIZE, 4); }
    public static NonNullList<ItemStack> offhand(Inventory i) { return new SlotView(i, Inventory.SLOT_OFFHAND, 1); }
    public static ItemStack getArmor(Inventory i, int slot) { return i.getItem(Inventory.INVENTORY_SIZE + slot); }
    public static int selected(Inventory i) { return i.getSelectedSlot(); }
    public static void setSelected(Inventory i, int slot) { i.setSelectedSlot(slot); }
    public static ItemStack selectedItem(Inventory i) { return i.getSelectedItem(); }

    public static void startOpen(Container c, Player p) { c.startOpen(p); }
    public static void stopOpen(Container c, Player p) { c.stopOpen(p); }
    /** For an override made for players: nothing else opened containers before 1.21.9. */
    public static Player opener(net.minecraft.world.entity.ContainerUser user) { return user instanceof Player p ? p : null; }

    /** The parrot on a shoulder as the tag it was kept as; empty when there is none. */
    private static CompoundTag shoulder(Player p, boolean left) {
        if (p instanceof ServerPlayer s) return left ? s.getShoulderEntityLeft() : s.getShoulderEntityRight();
        CompoundTag tag = new CompoundTag();
        (left ? p.getShoulderParrotLeft() : p.getShoulderParrotRight()).ifPresent(v -> {
            tag.putString("id", "minecraft:parrot");
            tag.putInt("Variant", v.getId());
        });
        return tag;
    }
    public static CompoundTag shoulderLeft(Player p) { return shoulder(p, true); }
    public static CompoundTag shoulderRight(Player p) { return shoulder(p, false); }

    // Owners are references since 1.21.5

    public static UUID ownerId(OwnableEntity e) { return e.getOwnerReference() == null ? null : e.getOwnerReference().getUUID(); }
    public static UUID mobOwnerId(Mob e) { return e instanceof OwnableEntity o ? ownerId(o) : null; }
    public static boolean isSaddled(Mob e) { return e.isSaddled(); }

    // Villagers are described by holders since 1.21.5

    public static VillagerProfession profession(VillagerData d) { return d.profession().value(); }
    public static VillagerType villagerType(VillagerData d) { return d.type().value(); }
    public static int villagerLevel(VillagerData d) { return d.level(); }
    public static VillagerData withProfession(VillagerData d, VillagerProfession p) {
        return d.withProfession(WorldRegistries.holder(BuiltInRegistries.VILLAGER_PROFESSION, p));
    }
    public static VillagerData withType(VillagerData d, VillagerType t) { return d.withType(WorldRegistries.holder(BuiltInRegistries.VILLAGER_TYPE, t)); }
    public static VillagerData withLevel(VillagerData d, int level) { return d.withLevel(level); }
    public static VillagerData newVillagerData(VillagerType t, VillagerProfession p, int level) {
        return new VillagerData(WorldRegistries.holder(BuiltInRegistries.VILLAGER_TYPE, t), WorldRegistries.holder(BuiltInRegistries.VILLAGER_PROFESSION, p), level);
    }
    public static VillagerProfession professionValue(ResourceKey<VillagerProfession> key) { return BuiltInRegistries.VILLAGER_PROFESSION.getValue(key); }
    public static VillagerType typeValue(ResourceKey<VillagerType> key) { return BuiltInRegistries.VILLAGER_TYPE.getValue(key); }

    // Sounds and events

    public static SoundEvent sound(Holder<SoundEvent> h) { return h == null ? null : h.value(); }
    public static SoundEvent soundReference(Holder.Reference<SoundEvent> h) { return h.value(); }
    public static GameEvent gameEventReference(Holder.Reference<GameEvent> h) { return h.value(); }
    public static Holder<GameEvent> eventHolder(GameEvent e) { return WorldRegistries.holder(BuiltInRegistries.GAME_EVENT, e); }

    public static boolean arrowInGround(AbstractArrow a) { return ((dev.universalcraft.world.mixin.ArrowAccess) a).universalcraft$inGround(); }
    public static void setArrowInGround(AbstractArrow a, boolean value) { ((dev.universalcraft.world.mixin.ArrowAccess) a).universalcraft$setInGround(value); }
    public static double arrowDamage(AbstractArrow a) { return ((dev.universalcraft.world.mixin.ArrowAccess) a).universalcraft$baseDamage(); }
}

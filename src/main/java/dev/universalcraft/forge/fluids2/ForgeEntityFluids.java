package dev.universalcraft.forge.fluids2;

import dev.universalcraft.forge.ForgeFluids;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidType;

import java.util.Map;

/**
 * Forge 1.20.1's entity-in-fluid rules, for fluids whose type a converted Forge mod made ({@link ForgeFluids#isModType}).
 *
 * <p>Forge's patched Entity measured, once a tick in its fluid update, how deep the entity's box was in each fluid type,
 * pushed it with each type's current scaled by the type's motion scale, scaled its fall distance by the types' fall
 * distance modifiers, put out its fire in types that extinguish, and noted the type at its eyes. The game (1.21.10 and
 * 26.4) does the same only for water and lava, by tag. {@link #update} does Forge's part right after the game's own
 * fluid update (Fluids2EntityMixin), so water and lava stay exactly the game's and Forge mod fluids get Forge's rules.
 * The heights it records are what Forge's {@code Entity.getFluidTypeHeight} answered (all types, the game's included).
 */
public final class ForgeEntityFluids {
    private ForgeEntityFluids() { }

    /** One type's running numbers while the entity's box is scanned (Forge's FluidCalcs). */
    private static final class Calc {
        double height;
        Vec3 current = Vec3.ZERO;
        int count;
    }

    /**
     * Forge's updateFluidHeightAndDoFluidPushing plus the rest of its updateInWaterStateAndDoFluidPushing and
     * updateFluidOnEyes, for the entity's current position. {@code inBoat}: the entity rides a boat (Forge then skipped
     * the fall distance and fire rules).
     */
    public static void update(Entity entity, boolean inBoat) {
        Fluids2Entity data = (Fluids2Entity) entity;
        Object2DoubleMap<FluidType> heights = data.universalcraft$typeHeights();
        heights.clear();
        data.universalcraft$setEyeType(ForgeFluids.EMPTY_TYPE);
        if (entity.touchingUnloadedChunk()) return;
        Level level = entity.level();
        AABB box = entity.getBoundingBox().deflate(0.001D);
        int x0 = Mth.floor(box.minX), x1 = Mth.ceil(box.maxX);
        int y0 = Mth.floor(box.minY), y1 = Mth.ceil(box.maxY);
        int z0 = Mth.floor(box.minZ), z1 = Mth.ceil(box.maxZ);
        boolean pushable = entity.isPushedByFluid();
        Map<FluidType, Calc> calcs = null;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x < x1; x++) {
            for (int y = y0; y < y1; y++) {
                for (int z = z0; z < z1; z++) {
                    pos.set(x, y, z);
                    FluidState state = level.getFluidState(pos);
                    if (state.isEmpty()) continue;
                    FluidType type = ForgeFluids.type(state.getType());
                    if (type.isAir()) continue;
                    double top = y + state.getHeight(level, pos);
                    if (top < box.minY) continue;
                    if (calcs == null) calcs = new Object2ObjectArrayMap<>(2);
                    Calc calc = calcs.computeIfAbsent(type, t -> new Calc());
                    calc.height = Math.max(calc.height, top - box.minY);
                    if (pushable && type.canPushEntity(entity)) {
                        Vec3 flow = state.getFlow(level, pos);
                        if (calc.height < 0.4D) flow = flow.scale(calc.height);
                        calc.current = calc.current.add(flow);
                        calc.count++;
                    }
                }
            }
        }
        if (calcs != null) {
            Float fallModifier = null;
            boolean extinguish = false;
            for (Map.Entry<FluidType, Calc> e : calcs.entrySet()) {
                FluidType type = e.getKey();
                heights.put(type, e.getValue().height);
                if (!ForgeFluids.isModType(type)) continue; // the game moved the entity in its own fluids already
                push(entity, type, e.getValue());
                float modifier = type.getFallDistanceModifier(entity);
                fallModifier = fallModifier == null ? modifier : Math.min(fallModifier, modifier);
                extinguish |= type.canExtinguish(entity);
            }
            if (!inBoat) {
                if (fallModifier != null) entity.fallDistance *= fallModifier;
                if (extinguish) entity.clearFire();
            }
        }
        updateEyes(entity, data, inBoat);
    }

    /** Vanilla 1.20.1's current push for one fluid, with the type's motion scale (Forge's per-type version). */
    private static void push(Entity entity, FluidType type, Calc calc) {
        Vec3 current = calc.current;
        if (!(current.length() > 0.0D)) return;
        if (calc.count > 0) current = current.scale(1.0D / calc.count);
        if (!(entity instanceof Player)) current = current.normalize();
        Vec3 motion = entity.getDeltaMovement();
        current = current.scale(type.motionScale(entity));
        if (Math.abs(motion.x) < 0.003D && Math.abs(motion.z) < 0.003D && current.length() < 0.0045000000000000005D) {
            current = current.normalize().scale(0.0045000000000000005D);
        }
        entity.setDeltaMovement(motion.add(current));
    }

    /** Forge's updateFluidOnEyes: the type whose surface is above the entity's eyes. */
    private static void updateEyes(Entity entity, Fluids2Entity data, boolean inBoat) {
        double eyeY = entity.getEyeY() - 0.11111111F;
        Entity vehicle = entity.getVehicle();
        if (inBoat && vehicle != null && !vehicle.isUnderWater() && vehicle.getBoundingBox().maxY >= eyeY && vehicle.getBoundingBox().minY <= eyeY) return;
        Level level = entity.level();
        BlockPos pos = BlockPos.containing(entity.getX(), eyeY, entity.getZ());
        FluidState state = level.getFluidState(pos);
        if (pos.getY() + state.getHeight(level, pos) > eyeY) data.universalcraft$setEyeType(ForgeFluids.type(state.getType()));
    }

    /** Forge's Entity.getFluidTypeHeight. */
    public static double height(Entity entity, FluidType type) {
        return ((Fluids2Entity) entity).universalcraft$typeHeights().getDouble(type);
    }

    /** The Forge mod type at the entity's eyes, or null if the eyes are in none (or in the game's or another mod's fluid). */
    public static FluidType eyeModType(Entity entity) {
        FluidType type = ((Fluids2Entity) entity).universalcraft$eyeType();
        return ForgeFluids.isModType(type) ? type : null;
    }

    /** Whether the entity is in any Forge mod type that passes the test (Forge's isInFluidType(predicate)). */
    public static boolean inModType(Entity entity, java.util.function.Predicate<FluidType> test) {
        for (Object2DoubleMap.Entry<FluidType> e : ((Fluids2Entity) entity).universalcraft$typeHeights().object2DoubleEntrySet()) {
            if (ForgeFluids.isModType(e.getKey()) && test.test(e.getKey())) return true;
        }
        return false;
    }

    /** Whether the entity is in a fluid that is neither the game's water or lava nor a Forge mod's (another Fabric mod's). */
    public static boolean inOtherFluid(Entity entity) {
        for (FluidType type : ((Fluids2Entity) entity).universalcraft$typeHeights().keySet()) {
            if (!ForgeFluids.isVanilla(type) && !ForgeFluids.isModType(type)) return true;
        }
        return false;
    }

    /**
     * The Forge mod type that Forge's LivingEntity.travel moved the entity by: the type of the fluid at its block
     * position, if the entity is in that type; null otherwise.
     */
    public static FluidType travelType(LivingEntity entity) {
        FluidType type = ForgeFluids.type(entity.level().getFluidState(entity.blockPosition()).getType());
        return ForgeFluids.isModType(type) && height(entity, type) > 0.0D ? type : null;
    }

    /** Forge's getMaxHeightFluidType: the deepest type the entity is in, or the empty type. */
    public static FluidType maxHeightType(Entity entity) {
        FluidType best = ForgeFluids.EMPTY_TYPE;
        double most = Double.NEGATIVE_INFINITY;
        for (Object2DoubleMap.Entry<FluidType> e : ((Fluids2Entity) entity).universalcraft$typeHeights().object2DoubleEntrySet()) {
            if (e.getDoubleValue() > most) {
                most = e.getDoubleValue();
                best = e.getKey();
            }
        }
        return best;
    }

    /** Forge's added float test (FloatGoal, Swim): in a Forge mod type it can swim in, deeper than its jump threshold. */
    public static boolean floatsIn(LivingEntity entity) {
        double threshold = entity.getFluidJumpThreshold();
        for (Object2DoubleMap.Entry<FluidType> e : ((Fluids2Entity) entity).universalcraft$typeHeights().object2DoubleEntrySet()) {
            if (ForgeFluids.isModType(e.getKey()) && e.getKey().canSwim(entity) && e.getDoubleValue() > threshold) return true;
        }
        return false;
    }
}

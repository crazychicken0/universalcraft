package dev.universalcraft.legacy;

import dev.universalcraft.legacy.forge.fml.common.registry.EntityRegistry;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** The game supplies passenger handling. The old seat supplies its placement, riding height and lifetime. */
public abstract class LegacyMount extends Entity {
    public static final float SIZE = 0.01F;
    public float field_70130_N = SIZE, field_70131_O = SIZE;

    protected LegacyMount(Level level, Class<? extends LegacyMount> owner) {
        super(EntityRegistry.mountType(owner), level);
        setNoGravity(true);
    }

    public abstract double func_70042_X();
    public abstract void func_70030_z();

    // 26.4 startRiding rejects types built with noSave(). Exclude transient anchors from chunk saves here
    // so an occupied seat can still participate in the game's player vehicle handling.
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        try {
            func_70030_z();
        } catch (LinkageError error) {
            Legacy.linkageError("mount update " + getClass().getName(), error);
            discard();
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        double offset = Legacy.guard(() -> "mount offset " + getClass().getName(), 0.0, this::func_70042_X);
        return new Vec3(0, offset, 0);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    // Forge112 only selects entities whose legacy counterparts to these methods are empty.
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) { }

    @Override
    protected void readAdditionalSaveData(ValueInput input) { }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) { }
}

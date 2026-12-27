package dev.universalcraft.shim;

import net.minecraft.core.dispenser.BlockSource;

/** Stands in on 26.4 for OptionalDispenseItemBehavior: the click on success (1000), the failure click (1001) if not. */
public abstract class T11OptionalDispense extends T11DefaultDispense {
    private boolean success = true;

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    @Override
    protected void playSound(BlockSource source) {
        source.level().levelEvent(isSuccess() ? 1000 : 1001, source.pos(), 0);
    }
}

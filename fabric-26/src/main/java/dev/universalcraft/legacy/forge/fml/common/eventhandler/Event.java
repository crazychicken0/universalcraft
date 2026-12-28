package dev.universalcraft.legacy.forge.fml.common.eventhandler;

public class Event {
    private boolean canceled;

    public void setCanceled(boolean canceled) {
        this.canceled = canceled;
    }

    public boolean isCanceled() {
        return canceled;
    }
}

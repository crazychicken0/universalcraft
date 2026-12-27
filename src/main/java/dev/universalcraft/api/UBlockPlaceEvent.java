package dev.universalcraft.api;

import java.util.List;

/**
 * An entity placed blocks (more than one for doors, beds and the like). Cancelling puts back what was there and the
 * item is not used up.
 */
public final class UBlockPlaceEvent extends UEvent {
    private final List<UPlacedBlock> blocks;
    private final UBlockState against;
    private final UEntity entity;
    private boolean cancelled;

    /** Made by the backend; mods receive it. */
    public UBlockPlaceEvent(ULevel level, List<UPlacedBlock> blocks, UBlockState against, UEntity entity) {
        super(level);
        this.blocks = List.copyOf(blocks);
        this.against = against;
        this.entity = entity;
    }

    /** Every block the placement changed. */
    public List<UPlacedBlock> blocks() {
        return blocks;
    }

    /** The state of the block placed against. */
    public UBlockState against() {
        return against;
    }

    /** Who placed it, or null. */
    public UEntity entity() {
        return entity;
    }

    /** Whether the placement is undone. */
    public boolean cancelled() {
        return cancelled;
    }

    /** Undoes the placement, or allows it again. */
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }
}
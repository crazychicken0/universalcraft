package dev.universalcraft.api;

/** May this entity change blocks (or pick up items): the mobGriefing rule, which listeners may override. */
public final class UMobGriefingEvent extends UEvent {
    private final UEntity entity;
    private final boolean rule;
    private Decision decision = Decision.DEFAULT;

    public UMobGriefingEvent(ULevel level, UEntity entity, boolean rule) {
        super(level);
        this.entity = entity;
        this.rule = rule;
    }

    public UEntity entity() {
        return entity;
    }

    /** The game rule's value. */
    public boolean rule() {
        return rule;
    }

    public Decision decision() {
        return decision;
    }

    public void setDecision(Decision decision) {
        this.decision = decision;
    }

    public boolean allowed() {
        return decision.apply(rule);
    }
}
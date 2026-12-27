package dev.universalcraft.api;

/** May this entity change blocks (or pick up items): the mobGriefing rule, which listeners may override. */
public final class UMobGriefingEvent extends UEvent {
    private final UEntity entity;
    private final boolean rule;
    private Decision decision = Decision.DEFAULT;

    /** Made by the backend; mods receive it. */
    public UMobGriefingEvent(ULevel level, UEntity entity, boolean rule) {
        super(level);
        this.entity = entity;
        this.rule = rule;
    }

    /** The entity asking. */
    public UEntity entity() {
        return entity;
    }

    /** The game rule's value. */
    public boolean rule() {
        return rule;
    }

    /** The listeners' answer so far. */
    public Decision decision() {
        return decision;
    }

    /** Sets the answer. */
    public void setDecision(Decision decision) {
        this.decision = decision;
    }

    /** The final answer. */
    public boolean allowed() {
        return decision.apply(rule);
    }
}
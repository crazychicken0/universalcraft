package dev.universalcraft.api;

/** A listener's answer to a question the game has its own answer to. */
public enum Decision {
    /** Do what the game would do. */
    DEFAULT,
    /** Yes. */
    ALLOW,
    /** No. */
    DENY;

    /** The final answer, given what the game would have done. */
    public boolean apply(boolean vanilla) {
        return this == ALLOW || this == DEFAULT && vanilla;
    }
}
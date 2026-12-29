package net.neoforged.neoforge.capabilities;

/** Told when the capabilities at a position may have changed; false when it wants to hear no more. */
@FunctionalInterface
public interface ICapabilityInvalidationListener {
    boolean onInvalidate();
}

package dev.universalcraft.shim;

/**
 * mantle26 (26.4): PropertyDispatch.TriFunction, a plain three-argument function that moved with data generation to
 * the client package and lost this nested interface (class rule in mantle26-26.rules). Mantle uses it as the type of
 * its sign item factory.
 */
@FunctionalInterface
public interface M26TriFunction<P1, P2, P3, R> {
    R apply(P1 p1, P2 p2, P3 p3);
}

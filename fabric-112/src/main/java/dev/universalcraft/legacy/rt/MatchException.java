package dev.universalcraft.legacy.rt;

/** Stands in for java.lang.MatchException (Java 21), thrown when an exhaustive switch meets an unknown subtype. */
public class MatchException extends RuntimeException {
    public MatchException(String message, Throwable cause) {
        super(message, cause);
    }
}

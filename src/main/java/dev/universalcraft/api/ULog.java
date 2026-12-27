package dev.universalcraft.api;

/** A mod's log. Every method works on either side. */
public interface ULog {
    /** Writes a normal line. */
    void info(String message);

    /** Writes a warning. */
    void warn(String message);

    /** Writes an error. */
    void error(String message);

    /** Writes an error with the exception's stack trace. */
    void error(String message, Throwable cause);
}
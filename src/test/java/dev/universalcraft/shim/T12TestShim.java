package dev.universalcraft.shim;

/** Test only (Tinkers12Test): a shim that gives a supertype of what the old method gave. */
public final class T12TestShim {
    private T12TestShim() { }

    public static CharSequence make() {
        return "made";
    }
}

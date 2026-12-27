package dev.universalcraft.shim;

/**
 * ResourceLocation.Dummy of 1.20.4 and older (world26): only a marker parameter of the constructor that skips
 * validation, always given null. Mods' own constructors keep it as a parameter of this type.
 */
public final class W26IdDummy {
    private W26IdDummy() { }
}

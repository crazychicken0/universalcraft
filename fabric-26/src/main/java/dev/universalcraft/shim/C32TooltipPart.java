package dev.universalcraft.shim;

/** The 26.4 copy of C32TooltipPart (1.20.1's ItemStack.TooltipPart), with the names the 26.4 translation gives. */
public enum C32TooltipPart {
    ENCHANTMENTS,
    MODIFIERS,
    UNBREAKABLE,
    CAN_DESTROY,
    CAN_PLACE,
    ADDITIONAL,
    DYE,
    UPGRADES;

    public int getMask() {
        return 1 << ordinal();
    }
}

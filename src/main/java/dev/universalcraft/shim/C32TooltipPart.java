package dev.universalcraft.shim;

/**
 * 1.20.1's ItemStack.TooltipPart, gone since 1.20.5 (class rule in client32.rules): the parts of an item's tooltip and
 * their bits in the HideFlags mask, which Forge's Item.getDefaultTooltipHideFlags returns (see C32ClientHooks.hide,
 * which reads the same bits). Constants and getMask under their 1.20.1 intermediary names; fabric-26 has its own copy.
 */
public enum C32TooltipPart {
    /** ENCHANTMENTS */
    field_25768,
    /** MODIFIERS */
    field_25769,
    /** UNBREAKABLE */
    field_25770,
    /** CAN_DESTROY */
    field_25771,
    /** CAN_PLACE */
    field_25772,
    /** ADDITIONAL */
    field_25773,
    /** DYE */
    field_25774,
    /** UPGRADES */
    field_41945;

    /** getMask() */
    public int method_30269() {
        return 1 << ordinal();
    }
}

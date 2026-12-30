package dev.universalcraft.legacy.game;

import dev.universalcraft.legacy.ICriterionTrigger;
import dev.universalcraft.legacy.Legacy;
import dev.universalcraft.legacy.PlacedBlockTrigger;

public final class CriteriaTriggers {
    private static final PlacedBlockTrigger PLACED = new PlacedBlockTrigger();

    public static PlacedBlockTrigger field_193137_x() {
        return PLACED;
    }

    public static <T extends dev.universalcraft.legacy.ICriterionInstance> ICriterionTrigger<T> func_192118_a(ICriterionTrigger<T> trigger) {
        Legacy.unsupported("advancement triggers of a mod's own");
        return trigger;
    }
}

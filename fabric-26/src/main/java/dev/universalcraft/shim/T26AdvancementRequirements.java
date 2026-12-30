package dev.universalcraft.shim;

import net.minecraft.advancements.AdvancementRequirements;

import java.util.Arrays;
import java.util.List;

/** The mutable 1.20 advancement requirement matrix used by old Forge mods. */
public final class T26AdvancementRequirements {
    private T26AdvancementRequirements() { }

    public static String[][] legacy(AdvancementRequirements requirements) {
        return requirements.requirements().stream().map(group -> group.toArray(String[]::new)).toArray(String[][]::new);
    }

    public static AdvancementRequirements current(String[][] requirements) {
        if (requirements == null) return AdvancementRequirements.EMPTY;
        return new AdvancementRequirements(Arrays.stream(requirements).map(List::of).toList());
    }

}

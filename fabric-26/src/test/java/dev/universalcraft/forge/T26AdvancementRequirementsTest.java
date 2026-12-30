package dev.universalcraft.forge;

import dev.universalcraft.shim.T26AdvancementRequirements;
import net.minecraft.advancements.AdvancementRequirements;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class T26AdvancementRequirementsTest {
    @Test
    void oldMatrixRoundTripsThroughTargetRequirements() {
        String[][] old = {{"first", "alternate"}, {"second"}};

        AdvancementRequirements current = T26AdvancementRequirements.current(old);

        assertEquals(List.of(List.of("first", "alternate"), List.of("second")), current.requirements());
        String[][] roundTrip = T26AdvancementRequirements.legacy(current);
        assertEquals(List.of(List.of("first", "alternate"), List.of("second")),
                java.util.Arrays.stream(roundTrip).map(List::of).toList());
    }
}

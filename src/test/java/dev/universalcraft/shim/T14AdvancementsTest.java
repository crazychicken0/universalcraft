package dev.universalcraft.shim;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Advancement ids for mods from before 1.20.2: found by the object, since equal advancements have different ids. */
class T14AdvancementsTest {
    private static Advancement bare() {
        return new Advancement(Optional.empty(), Optional.empty(), AdvancementRewards.EMPTY, Map.of(),
                AdvancementRequirements.EMPTY, false);
    }

    private static AdvancementHolder holder(String path) {
        return new AdvancementHolder(ResourceLocation.fromNamespaceAndPath("test", path), bare());
    }

    @Test
    void findsTheHolderOfThisVeryAdvancement() {
        AdvancementHolder first = holder("first"), second = holder("second");
        assertEquals(first.value(), second.value());
        assertEquals(second.id(), T14Advancements.find(second.value(), List.of(first, second)));
        assertNull(T14Advancements.find(bare(), List.of(first, second)));
    }

    @Test
    void remembersEqualAdvancementsApart() {
        AdvancementHolder first = holder("first"), second = holder("second");
        C32Advancements.remember(first);
        C32Advancements.remember(second);
        assertEquals(first.id(), C32Advancements.id(first.value()));
        assertEquals(second.id(), C32Advancements.id(second.value()));
        assertNull(C32Advancements.id(bare()));
    }

    @Test
    void remembersAnAdvancementFromAReloadManagerBeforeItIsPublished() {
        AdvancementHolder staged = holder("staged");

        assertEquals(staged.value(), T14Advancements.remember(staged));
        assertEquals(staged.id(), T14Advancements.id(staged.value()));
    }
}

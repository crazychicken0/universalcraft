package dev.universalcraft.shim;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoonlightPostEffectsTest {
    record Group(String name, float priority) {}

    @Test
    void rebuildsGroupsInPriorityOrderWithoutRemovingOrDuplicatingExistingRequests() {
        var groups = new MoonlightPostEffects.Groups();
        var level = new Object();
        var high = new Group("head", 2);
        var low = new Group("camera", 1);
        var vanilla = Identifier.parse("minecraft:creeper");
        var custom = Identifier.parse("demo:folder/night");
        var other = Identifier.parse("other:active");
        groups.set(level, Identifier.parse("demo:shaders/post/folder/night.json"), high);
        groups.set(level, Identifier.parse("minecraft:post_effect/creeper.json"), low);
        var frame = new ArrayList<>(List.of(other));
        groups.append(level, frame, id -> true);
        groups.append(level, frame, id -> true);
        assertEquals(List.of(other, vanilla, custom), frame);

        frame = new ArrayList<>(List.of(other, vanilla));
        groups.set(level, vanilla, new Group("head", 2));
        groups.set(level, null, low);
        groups.append(level, frame, id -> true);
        assertEquals(List.of(other, vanilla), frame);
        groups.set(level, null, high);
        groups.append(level, frame, id -> true);
        assertEquals(List.of(other, vanilla), frame);
        frame.clear();
        groups.append(level, frame, id -> true);
        assertTrue(frame.isEmpty());
    }

    @Test
    void missingEffectsCanAppearAfterResourceReloadButDoNotSurviveAWorldChange() {
        var groups = new MoonlightPostEffects.Groups();
        var level = new Object();
        var shader = Identifier.parse("demo:night");
        var frame = new ArrayList<Identifier>();
        groups.set(level, shader, new Group("camera", 1));
        groups.append(level, frame, id -> false);
        assertTrue(frame.isEmpty());
        groups.append(level, frame, shader::equals);
        assertEquals(List.of(shader), frame);
        frame.clear();
        groups.append(new Object(), frame, id -> true);
        assertTrue(frame.isEmpty());
    }
}

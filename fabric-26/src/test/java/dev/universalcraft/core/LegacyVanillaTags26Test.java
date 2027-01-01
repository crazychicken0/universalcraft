package dev.universalcraft.core;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagFile;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LegacyVanillaTags26Test {
    @Test
    void musicDiscsIncludeNonCreeperDropsAndModdedDiscs() throws IOException {
        assertAlias("item/music_discs", "c:music_discs", "minecraft:music_disc_pigstep", "example:disc");
    }

    @Test
    void tallFlowersUseTheConventionTagInBothRegistries() throws IOException {
        for (String registry : List.of("item", "block")) {
            assertAlias(registry + "/tall_flowers", "c:flowers/tall", "minecraft:pitcher_plant", "example:tall_bloom");
        }
    }

    private static void assertAlias(String path, String target, String vanilla, String modded) throws IOException {
        try (var resource = LegacyVanillaTags26Test.class.getResourceAsStream("/data/minecraft/tags/" + path + ".json")) {
            assertNotNull(resource, path);
            var json = JsonParser.parseReader(new InputStreamReader(resource, StandardCharsets.UTF_8));
            TagFile file = TagFile.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
            assertFalse(file.replace(), "Leave contributions from other packs intact");
            var lookup = new TagEntry.Lookup<String>() {
                @Override public String element(Identifier id, boolean required) {
                    return fail("Expected a tag reference, found " + id);
                }

                @Override public List<String> tag(Identifier id) {
                    assertEquals(target, id.toString());
                    return List.of(vanilla, modded);
                }
            };
            var resolved = new ArrayList<String>();
            for (var entry : file.entries()) assertTrue(entry.build(lookup, resolved::add));
            assertEquals(List.of(vanilla, modded), resolved);
        }
    }
}

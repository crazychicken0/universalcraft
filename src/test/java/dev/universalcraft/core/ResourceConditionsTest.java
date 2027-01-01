package dev.universalcraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ResourceConditionsTest {
    @Test
    void fromModBecomesAnAdditionalResourceCondition() {
        Map<String, byte[]> files = new HashMap<>();
        files.put("data/moonlight/map_markers/aether_portal.json", ("{\"id\":\"moonlight:aether_portal\","
                + "\"from_mod\":\"aether\",\"fabric:load_conditions\":[{\"condition\":\"fabric:true\"}]}")
                .getBytes(StandardCharsets.UTF_8));

        ResourceConditions.convert(files);

        var resource = Converter.json(files.get("data/moonlight/map_markers/aether_portal.json"));
        assertFalse(resource.has("from_mod"));
        var conditions = resource.getAsJsonArray("fabric:load_conditions");
        assertEquals("fabric:true", conditions.get(0).getAsJsonObject().get("condition").getAsString());
        assertEquals("fabric:all_mods_loaded", conditions.get(1).getAsJsonObject().get("condition").getAsString());
        assertEquals("aether", conditions.get(1).getAsJsonObject().getAsJsonArray("values").get(0).getAsString());
    }
}

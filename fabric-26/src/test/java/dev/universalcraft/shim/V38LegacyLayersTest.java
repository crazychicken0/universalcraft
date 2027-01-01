package dev.universalcraft.shim;

import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Old mods look up flat part names on the banner and player layers that 26.4 split into other layers. */
class V38LegacyLayersTest {
    @Test
    void bannerLayerHasTheFlagOnTheRoot() {
        ModelPart standing = V38Signs.bannerLayer(true).bakeRoot();
        assertNotNull(standing.getChild("flag"));
        assertNotNull(standing.getChild("bar"));
        assertNotNull(standing.getChild("pole"));
        ModelPart wall = V38Signs.bannerLayer(false).bakeRoot();
        assertNotNull(wall.getChild("flag"));
    }

    @Test
    void playerLayerHasTheOldFlatParts() {
        ModelPart root = V38Signs.legacyPlayerLayer(false).bakeRoot();
        for (String part : new String[]{"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg",
                "left_sleeve", "right_sleeve", "left_pants", "right_pants", "jacket", "cloak", "ear"}) {
            assertNotNull(root.getChild(part), "missing old player part " + part);
        }
    }

    @Test
    void slimPlayerLayerAlsoHasTheFlatArmAndSleeveParts() {
        ModelPart root = V38Signs.legacyPlayerLayer(true).bakeRoot();
        for (String part : new String[]{"right_arm", "left_arm", "left_sleeve", "right_sleeve"}) {
            assertNotNull(root.getChild(part), "missing old slim player part " + part);
        }
    }
}

package dev.universalcraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigTableListTest {
    /** A mod's list of tables is read back as configs, so its validator accepts it and the user's edit stays. */
    @Test
    void tablesInAListKeepTheUsersValues(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("a.toml");
        Files.writeString(file, "rules = [{host = \"mine\"}]\n");
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        ForgeConfigSpec.ConfigValue<List<? extends Object>> rules = builder.defineList("rules", List.of(), o -> o instanceof UnmodifiableConfig);
        ForgeConfigSpec spec = builder.build();

        spec.load(file, () -> { });

        assertTrue(rules.get().get(0) instanceof UnmodifiableConfig);
        assertEquals("mine", ((UnmodifiableConfig) rules.get().get(0)).get("host"));
        assertTrue(Files.readString(file).contains("mine"));
    }
}

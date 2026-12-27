package net.neoforged.fml.loading;

/** The loader's own settings. There is no fml.toml here, so these are fixed at what is true under Fabric. */
public class FMLConfig {
    public static String getConfigValue(ConfigValue v) {
        return (String) v.value;
    }

    public static boolean getBoolConfigValue(ConfigValue v) {
        return (Boolean) v.value;
    }

    public static int getIntConfigValue(ConfigValue v) {
        return (Integer) v.value;
    }

    public static String defaultConfigPath() {
        return getConfigValue(ConfigValue.DEFAULT_CONFIG_PATH);
    }

    public enum ConfigValue {
        // Config files are only read when their time comes, and no loader window opens before the game's own.
        DISABLE_CONFIG_WATCHER(true), EARLY_WINDOW_CONTROL(false), MAX_THREADS(-1), VERSION_CHECK(false), DEBUG_OPENGL(false),
        DEFAULT_CONFIG_PATH("defaultconfigs"), DISABLE_OPTIMIZED_DFU(true), EARLY_WINDOW_PROVIDER("none"), EARLY_WINDOW_WIDTH(854),
        EARLY_WINDOW_HEIGHT(480), EARLY_WINDOW_MAXIMIZED(false), EARLY_LOADING_SCREEN_THEME(""), EARLY_WINDOW_FBSCALE(1),
        EARLY_WINDOW_SQUIR(false);

        private final Object value;

        ConfigValue(Object value) {
            this.value = value;
        }
    }
}

package dev.universalcraft.legacy.forge.common.config;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/** Config files are neither read nor written yet: every option has its default. */
public class Configuration {
    private final Map<String, ConfigCategory> categories = new HashMap<>();

    public Configuration(File file) {
        dev.universalcraft.legacy.Legacy.unsupported("config files (" + file.getName() + "); options keep their defaults");
    }

    public ConfigCategory getCategory(String name) {
        return categories.computeIfAbsent(name, n -> new ConfigCategory());
    }

    public void addCustomCategoryComment(String category, String comment) {
    }

    public boolean getBoolean(String name, String category, boolean otherwise, String comment) {
        return otherwise;
    }

    public int getInt(String name, String category, int otherwise, int min, int max, String comment) {
        return otherwise;
    }

    public float getFloat(String name, String category, float otherwise, float min, float max, String comment) {
        return otherwise;
    }

    public String[] getStringList(String name, String category, String[] otherwise, String comment) {
        return otherwise.clone();
    }

    public boolean hasChanged() {
        return false;
    }

    public void load() {
    }

    public void save() {
    }
}

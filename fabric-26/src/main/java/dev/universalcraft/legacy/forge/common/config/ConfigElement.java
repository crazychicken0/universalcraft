package dev.universalcraft.legacy.forge.common.config;

import java.util.ArrayList;
import java.util.List;

public class ConfigElement {
    public ConfigElement(ConfigCategory category) {
    }

    public List<Object> getChildElements() {
        return new ArrayList<>();
    }
}

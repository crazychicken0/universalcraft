package dev.universalcraft.legacy.forge.fml.client.event;

import dev.universalcraft.legacy.forge.fml.common.eventhandler.Event;

public class ConfigChangedEvent extends Event {
    public static class OnConfigChangedEvent extends ConfigChangedEvent {
        public String getModID() {
            return "";
        }
    }
}

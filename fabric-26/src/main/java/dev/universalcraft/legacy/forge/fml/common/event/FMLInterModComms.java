package dev.universalcraft.legacy.forge.fml.common.event;

import com.google.common.collect.ImmutableList;

public class FMLInterModComms {
    public static class IMCEvent {
        public ImmutableList<IMCMessage> getMessages() {
            return ImmutableList.of();
        }
    }

    public static class IMCMessage {
        public String key = "";

        public String getSender() {
            return "";
        }

        public String getStringValue() {
            return "";
        }

        public boolean isStringMessage() {
            return false;
        }
    }
}

package dev.universalcraft.legacy.forge.fml.common.network;

import dev.universalcraft.legacy.Gui;
import dev.universalcraft.legacy.forge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

public class NetworkRegistry {
    public static final NetworkRegistry INSTANCE = new NetworkRegistry();

    public SimpleNetworkWrapper newSimpleChannel(String name) {
        return new SimpleNetworkWrapper();
    }

    public void registerGuiHandler(Object mod, IGuiHandler handler) {
        Gui.register(mod, handler);
    }

    public static class TargetPoint {
        public TargetPoint(int dimension, double x, double y, double z, double range) {
        }
    }
}

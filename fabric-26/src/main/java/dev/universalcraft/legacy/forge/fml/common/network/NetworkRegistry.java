package dev.universalcraft.legacy.forge.fml.common.network;

import dev.universalcraft.legacy.Gui;
import dev.universalcraft.legacy.forge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

public class NetworkRegistry {
    public static final NetworkRegistry INSTANCE = new NetworkRegistry();

    public SimpleNetworkWrapper newSimpleChannel(String name) {
        return new SimpleNetworkWrapper(name);
    }

    public void registerGuiHandler(Object mod, IGuiHandler handler) {
        Gui.register(mod, handler);
    }

    public static class TargetPoint {
        public final int dimension;
        public final double x, y, z, range;

        public TargetPoint(int dimension, double x, double y, double z, double range) {
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.range = range;
        }
    }
}

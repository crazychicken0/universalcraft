package net.neoforged.neoforgespi.earlywindow;

/** Code to run on a client before the game opens its window. */
public interface GraphicsBootstrapper {
    String name();

    void bootstrap(String[] arguments);
}

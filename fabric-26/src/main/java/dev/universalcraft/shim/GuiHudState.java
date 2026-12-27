package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;

/** Client state the HUD code of before 26.1 read from fields and methods 26.4 moved (gui4-26.rules). */
public final class GuiHudState {
    private GuiHudState() {}

    /** Options.hideGui (F1): on 26.4 the HUD keeps it. There is one Options, the client's. */
    public static boolean hideGui(Options options) {
        return Minecraft.getInstance().gui.hud.isHidden();
    }

    /** Options.renderDebug (F3): whether the debug screen is shown. */
    public static boolean renderDebug(Options options) {
        return Minecraft.getInstance().getDebugOverlay().showDebugScreen();
    }

    /** Minecraft.cameraEntity, now private behind getCameraEntity(). */
    public static Entity cameraEntity(Minecraft mc) {
        return mc.getCameraEntity();
    }

    /** Minecraft.getProfiler(): the profiler of the thread, which on the client's thread is the client's. */
    public static ProfilerFiller profiler(Minecraft mc) {
        return Profiler.get();
    }
}

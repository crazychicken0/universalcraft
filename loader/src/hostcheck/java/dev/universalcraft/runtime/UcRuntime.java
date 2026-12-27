package dev.universalcraft.runtime;

import java.lang.reflect.Method;

/** Host checks, run when the dedicated server has started. One CHECK line each, then one SUMMARY line. */
public final class UcRuntime {
    private static void log(String s) { System.out.println("[UC-RUNTIME] " + s); }

    public static void serverStarted(Object server) {
        ClassLoader cl = UcRuntime.class.getClassLoader();
        int fails = 0;
        try {
            Class<?> base = Class.forName("net.fabricmc.loader.impl.launch.FabricLauncherBase", false, cl);
            Object launcher = base.getMethod("getLauncher").invoke(null);
            boolean ok = launcher.getClass().getName().equals("dev.universalcraft.loader.UcLauncher");
            log("CHECK " + (ok ? "ok" : "FAIL") + ": launcher is " + launcher.getClass().getName() + " (not Knot)");
            if (!ok) fails++;
            Class<?> fl = Class.forName("net.fabricmc.loader.api.FabricLoader", false, cl);
            Object inst = fl.getMethod("getInstance").invoke(null);
            int mods = ((java.util.Collection<?>) fl.getMethod("getAllMods").invoke(inst)).size();
            log("CHECK ok: Fabric layer answers FabricLoader.getInstance(), " + mods + " mods");
        } catch (ReflectiveOperationException e) {
            log("CHECK FAIL: Fabric layer: " + e); fails++;
        }
        boolean gameOk = "universalcraft".equals(server.getClass().getClassLoader().getName());
        log("CHECK " + (gameOk ? "ok" : "FAIL") + ": game classes loaded by " + server.getClass().getClassLoader().getName());
        if (!gameOk) fails++;
        try {
            Class<?> snow = Class.forName("net.minecraft.world.level.block.PowderSnowBlock", true, cl);
            Class<?> entity = Class.forName("net.minecraft.world.entity.Entity", false, cl);
            Method m = snow.getMethod("canEntityWalkOnPowderSnow", entity);
            Object r = m.invoke(null, (Object) null);
            boolean ok = Boolean.TRUE.equals(r);
            log("CHECK " + (ok ? "ok" : "FAIL") + ": PowderSnowBlock.canEntityWalkOnPowderSnow(null) = " + r + " (vanilla throws NPE; true = converted Forge mod ihatepowderedsnow's @Overwrite is live)");
            if (!ok) fails++;
        } catch (ReflectiveOperationException e) {
            Throwable c = e.getCause() != null ? e.getCause() : e;
            log("CHECK FAIL: PowderSnowBlock.canEntityWalkOnPowderSnow(null) threw " + c); fails++;
        }
        log("SUMMARY: " + (fails == 0 ? "all checks passed" : fails + " check(s) failed"));
    }
}

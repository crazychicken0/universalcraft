package dev.universalcraft.shim;

import com.mojang.renderpearl.backend.opengl.GlProgram;

/** Optional shader fallbacks used by legacy mods when shader-pack integrations are active. */
public final class LegacyShaderFallbacks26 {
    private LegacyShaderFallbacks26() { }

    public static GlProgram getRendertypeEntityCutoutShader() { return null; }
    public static GlProgram getRendertypeEntitySolidShader() { return null; }
    public static GlProgram getParticleShader() { return null; }
}

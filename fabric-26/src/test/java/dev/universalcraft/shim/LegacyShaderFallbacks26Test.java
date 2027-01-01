package dev.universalcraft.shim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNull;

class LegacyShaderFallbacks26Test {
    @Test
    void optionalVanillaShaderFallbacksAreNullOnThePipelineRenderer() {
        assertNull(LegacyShaderFallbacks26.getRendertypeEntityCutoutShader());
        assertNull(LegacyShaderFallbacks26.getRendertypeEntitySolidShader());
        assertNull(LegacyShaderFallbacks26.getParticleShader());
    }
}

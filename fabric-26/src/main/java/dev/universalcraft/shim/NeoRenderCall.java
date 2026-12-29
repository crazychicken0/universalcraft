package dev.universalcraft.shim;

/** Stand-in for Blaze3D's RenderCall (removed in 26.x), used by RenderSystem.recordRenderCall. */
@FunctionalInterface
public interface NeoRenderCall {
    void execute();
}

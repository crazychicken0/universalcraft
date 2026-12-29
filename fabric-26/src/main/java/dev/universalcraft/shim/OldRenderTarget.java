package dev.universalcraft.shim;

import com.mojang.blaze3d.pipeline.RenderTarget;

/** Keeps 1.21.1's RenderTarget(boolean) constructor and helper signatures for mod subclasses on 26.4. */
public abstract class OldRenderTarget extends RenderTarget {
    protected OldRenderTarget(boolean useDepth) {
        super("uc", null, null);
    }

    public void resize(int width, int height, boolean clearError) {
        super.resize(width, height);
    }

    public void setClearColor(float r, float g, float b, float a) {
        // 26.4 passes clear color per render pass instead of storing it on RenderTarget.
    }
}

package dev.universalcraft.shim;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * The copy for 26.4, with the names a mod's members have after translation to 26.4: there the old sprite and colour
 * fields already carry the quad particle's names. See the 1.21.10 copy.
 */
public abstract class ClientOldSheetParticle extends SingleQuadParticle {
    protected ClientOldSheetParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z, null);
    }

    protected ClientOldSheetParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
        super(level, x, y, z, xd, yd, zd, null);
    }

    /** getRenderType() */
    public abstract ParticleRenderType getRenderType();

    /** pickSprite(sprites) */
    public void pickSprite(SpriteSet sprites) {
        setSprite(sprites.get(random));
    }

    /** setSprite(sprite), public then. */
    @Override
    public void setSprite(TextureAtlasSprite sprite) {
        super.setSprite(sprite);
    }

    @Override
    protected Layer getLayer() {
        ParticleRenderType type = getRenderType();
        Layer layer = ClientParticles.layer(type);
        if (layer == null) throw new IllegalStateException("particle " + this + " has the render type " + type + ", which is no texture sheet");
        return layer;
    }

    @Override
    public ParticleRenderType getGroup() {
        return getRenderType() == ParticleRenderType.NO_RENDER ? ParticleRenderType.NO_RENDER : super.getGroup();
    }
}

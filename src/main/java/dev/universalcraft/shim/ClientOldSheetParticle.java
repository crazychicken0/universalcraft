package dev.universalcraft.shim;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * TextureSheetParticle, gone since 1.21.9 (rule "class" in client27.rules): a quad particle showing one sprite of a
 * texture sheet. Its sprite and colour are the quad particle's now (the rules rename the old fields), and the sheet it
 * named by its render type is the layer it is drawn in. A particle naming another render type than a sheet has no
 * layer to be drawn in; asking for it fails, as asking the old engine for an unknown sheet did. Methods carry the
 * intermediary names old mods call them by on 1.21.10; the 26.4 copy has Mojang's.
 */
public abstract class ClientOldSheetParticle extends SingleQuadParticle {
    protected ClientOldSheetParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z, null);
    }

    protected ClientOldSheetParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
        super(level, x, y, z, xd, yd, zd, null);
    }

    /** getRenderType(), which every old particle answered. */
    public abstract ParticleRenderType method_18122();

    /** pickSprite(sprites): a random one. */
    public void method_18140(SpriteSet sprites) {
        setSprite(sprites.get(random));
    }

    /** setSprite(sprite), public then. */
    public void method_18141(TextureAtlasSprite sprite) {
        setSprite(sprite);
    }

    /** setSpriteFromAge(sprites): the one for the particle's age, unless it was removed. */
    public void method_18142(SpriteSet sprites) {
        setSpriteFromAge(sprites);
    }

    @Override
    protected Layer getLayer() {
        ParticleRenderType type = method_18122();
        Layer layer = ClientParticles.layer(type);
        if (layer == null) throw new IllegalStateException("particle " + this + " has the render type " + type + ", which is no texture sheet");
        return layer;
    }

    @Override
    public ParticleRenderType getGroup() {
        // NO_RENDER still is a group the engine draws nothing of.
        return method_18122() == ParticleRenderType.NO_RENDER ? ParticleRenderType.NO_RENDER : super.getGroup();
    }
}

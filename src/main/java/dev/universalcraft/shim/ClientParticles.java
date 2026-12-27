package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Client particles of before 1.21.9 (rules in client27.rules). Particles then named one of five render types, each a
 * texture sheet and a way to blend it; since 1.21.9 a quad particle names a layer instead. The four sheet types an old
 * particle could name are kept as markers that {@link ClientOldSheetParticle} turns into the layer drawing the same
 * sheet the same way. CUSTOM (a particle drawing itself) has no counterpart and is left to the verifier.
 */
public final class ClientParticles {
    private ClientParticles() { }

    static final ParticleRenderType TERRAIN_SHEET = new ParticleRenderType("universalcraft:terrain_sheet");
    static final ParticleRenderType PARTICLE_SHEET_OPAQUE = new ParticleRenderType("universalcraft:particle_sheet_opaque");
    static final ParticleRenderType PARTICLE_SHEET_TRANSLUCENT = new ParticleRenderType("universalcraft:particle_sheet_translucent");
    static final ParticleRenderType PARTICLE_SHEET_LIT = new ParticleRenderType("universalcraft:particle_sheet_lit");

    /** ParticleRenderType.TERRAIN_SHEET: the block atlas, blended. */
    public static ParticleRenderType terrainSheet() {
        return TERRAIN_SHEET;
    }

    /** ParticleRenderType.PARTICLE_SHEET_OPAQUE: the particle atlas, not blended. */
    public static ParticleRenderType sheetOpaque() {
        return PARTICLE_SHEET_OPAQUE;
    }

    /** ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT: the particle atlas, blended. */
    public static ParticleRenderType sheetTranslucent() {
        return PARTICLE_SHEET_TRANSLUCENT;
    }

    /** ParticleRenderType.PARTICLE_SHEET_LIT: drawn exactly as PARTICLE_SHEET_OPAQUE was (same atlas, no blending). */
    public static ParticleRenderType sheetLit() {
        return PARTICLE_SHEET_LIT;
    }

    /** The layer of an old sheet render type; null for any other type. */
    static SingleQuadParticle.Layer layer(ParticleRenderType type) {
        if (type == TERRAIN_SHEET) return SingleQuadParticle.Layer.TERRAIN;
        if (type == PARTICLE_SHEET_OPAQUE || type == PARTICLE_SHEET_LIT) return SingleQuadParticle.Layer.OPAQUE;
        if (type == PARTICLE_SHEET_TRANSLUCENT) return SingleQuadParticle.Layer.TRANSLUCENT;
        return null;
    }

    /** The random source a particle provider is given now (createParticle's new last argument): the level's. */
    public static RandomSource random(ClientLevel level) {
        return level.getRandom();
    }

    /** Particle.setColor(r, g, b): only quad particles have a colour since 1.21.9; it never showed on any other. */
    public static void setColor(Particle particle, float r, float g, float b) {
        if (particle instanceof SingleQuadParticle quad) quad.setColor(r, g, b);
    }

    /** The sprite an item's breaking particle shows: as the game's own item particle providers pick it. */
    static TextureAtlasSprite itemSprite(ItemStack stack, ClientLevel level) {
        ItemStackRenderState state = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, stack, ItemDisplayContext.GROUND, level, null, 0);
        TextureAtlasSprite sprite = state.pickParticleIcon(level.getRandom());
        return sprite != null ? sprite : Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS).missingSprite();
    }
}

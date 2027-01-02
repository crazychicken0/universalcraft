package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The copy for 26.4 (rules in client27-26.rules), where render types have a shorthand, the block atlas has an opaque and
 * a translucent particle layer (TERRAIN_SHEET was blended), and item particles pick a material. See the 1.21.10 copy.
 */
public final class ClientParticles {
    private ClientParticles() { }

    static final ParticleRenderType TERRAIN_SHEET = new ParticleRenderType("universalcraft:terrain_sheet", "uct");
    static final ParticleRenderType PARTICLE_SHEET_OPAQUE = new ParticleRenderType("universalcraft:particle_sheet_opaque", "ucpo");
    static final ParticleRenderType PARTICLE_SHEET_TRANSLUCENT = new ParticleRenderType("universalcraft:particle_sheet_translucent", "ucpt");
    static final ParticleRenderType PARTICLE_SHEET_LIT = new ParticleRenderType("universalcraft:particle_sheet_lit", "ucpl");

    /** A mod's own render type that draws with its own code: 26.4 has no place for it, so nothing is drawn. */
    public static ParticleRenderType unsupportedType(Object old) {
        return ParticleRenderType.NO_RENDER;
    }

    public static ParticleRenderType terrainSheet() {
        return TERRAIN_SHEET;
    }

    public static ParticleRenderType sheetOpaque() {
        return PARTICLE_SHEET_OPAQUE;
    }

    public static ParticleRenderType sheetTranslucent() {
        return PARTICLE_SHEET_TRANSLUCENT;
    }

    public static ParticleRenderType sheetLit() {
        return PARTICLE_SHEET_LIT;
    }

    static SingleQuadParticle.Layer layer(ParticleRenderType type) {
        if (type == TERRAIN_SHEET) return SingleQuadParticle.Layer.TRANSLUCENT_TERRAIN;
        if (type == PARTICLE_SHEET_OPAQUE || type == PARTICLE_SHEET_LIT) return SingleQuadParticle.Layer.OPAQUE;
        if (type == PARTICLE_SHEET_TRANSLUCENT) return SingleQuadParticle.Layer.TRANSLUCENT;
        if (type.name().startsWith("universalcraft:legacy_particle_type/")) return SingleQuadParticle.Layer.TRANSLUCENT;
        return null;
    }

    public static RandomSource random(ClientLevel level) {
        return level.getRandom();
    }

    public static void setColor(Particle particle, float r, float g, float b) {
        if (particle instanceof SingleQuadParticle quad) quad.setColor(r, g, b);
    }

    static TextureAtlasSprite itemSprite(ItemStack stack, ClientLevel level) {
        ItemStackRenderState state = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, stack, ItemDisplayContext.GROUND, level, null, 0);
        Material.Baked material = state.pickParticleMaterial(level.getRandom());
        return material != null ? material.sprite() : Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS).missingSprite();
    }
}

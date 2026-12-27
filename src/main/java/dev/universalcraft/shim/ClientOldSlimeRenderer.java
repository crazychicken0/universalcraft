package dev.universalcraft.shim;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Slime;

/**
 * SlimeRenderer as it was before 1.21.2, for mod classes that extended it (rule "extend" in client26.rules). The game's
 * renderer still draws the slime from its state; the old questions are asked with the entity the state was extracted
 * from: the texture, as getTextureLocation(Slime) (by default the slime's) through the old getTextureLocation(Entity),
 * and whether to show the name, through the old shouldShowName(Entity), (LivingEntity) and (Mob), the last of which is
 * the game's own answer at the distance the game asked about. Methods are declared under their intermediary names: those
 * a mod's methods have after translation.
 */
public class ClientOldSlimeRenderer extends SlimeRenderer {
    /** The squared distance the game asked shouldShowName about; extraction happens on one thread. */
    private double distanceSq;

    public ClientOldSlimeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** The state, with the slime it was extracted from. */
    public static class State extends SlimeRenderState {
        public Slime entity;
    }

    /** getTextureLocation(entity) of EntityRenderer */
    public ResourceLocation method_3931(Entity entity) {
        return method_4116((Slime) entity);
    }

    /** getTextureLocation(slime) */
    public ResourceLocation method_4116(Slime slime) {
        return SLIME_LOCATION;
    }

    /** shouldShowName(entity) of EntityRenderer */
    protected boolean method_3921(Entity entity) {
        return method_4055((LivingEntity) entity);
    }

    /** shouldShowName(entity) of LivingEntityRenderer */
    protected boolean method_4055(LivingEntity entity) {
        return method_4071((Mob) entity);
    }

    /** shouldShowName(mob) of MobRenderer: the game's answer. */
    protected boolean method_4071(Mob mob) {
        return super.shouldShowName((Slime) mob, distanceSq);
    }

    @Override
    public ResourceLocation getTextureLocation(SlimeRenderState state) {
        return state instanceof State s && s.entity != null ? method_3931(s.entity) : super.getTextureLocation(state);
    }

    @Override
    protected boolean shouldShowName(Slime slime, double distanceSq) {
        this.distanceSq = distanceSq;
        return method_3921(slime);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Slime slime, SlimeRenderState state, float partialTick) {
        super.extractRenderState(slime, state, partialTick);
        if (state instanceof State s) s.entity = slime;
    }
}

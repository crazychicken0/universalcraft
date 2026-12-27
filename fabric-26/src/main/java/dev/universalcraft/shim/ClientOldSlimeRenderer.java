package dev.universalcraft.shim;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.cubemob.Slime;

/** The copy for 26.4, with the names a mod's methods have after translation to 26.4. See the 1.21.10 copy. */
public class ClientOldSlimeRenderer extends SlimeRenderer {
    private double distanceSq;

    public ClientOldSlimeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public static class State extends SlimeRenderState {
        public Slime entity;
    }

    /** getTextureLocation(entity) of EntityRenderer */
    public Identifier getTextureLocation(Entity entity) {
        return getTextureLocation((Slime) entity);
    }

    /** getTextureLocation(slime) */
    public Identifier getTextureLocation(Slime slime) {
        return SLIME_LOCATION;
    }

    /** shouldShowName(entity) of EntityRenderer */
    protected boolean shouldShowName(Entity entity) {
        return shouldShowName((LivingEntity) entity);
    }

    /** shouldShowName(entity) of LivingEntityRenderer */
    protected boolean shouldShowName(LivingEntity entity) {
        return shouldShowName((Mob) entity);
    }

    /** shouldShowName(mob) of MobRenderer: the game's answer. */
    protected boolean shouldShowName(Mob mob) {
        return super.shouldShowName((Slime) mob, distanceSq);
    }

    @Override
    public Identifier getTextureLocation(SlimeRenderState state) {
        return state instanceof State s && s.entity != null ? getTextureLocation((Entity) s.entity) : super.getTextureLocation(state);
    }

    @Override
    protected boolean shouldShowName(Slime slime, double distanceSq) {
        this.distanceSq = distanceSq;
        return shouldShowName((Entity) slime);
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

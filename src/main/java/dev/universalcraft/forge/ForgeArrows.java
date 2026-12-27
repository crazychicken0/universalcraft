package dev.universalcraft.forge;

/** What 1.20.1 kept on an arrow and the game no longer does (T8ArrowMixin; shims in T8Combat). */
public final class ForgeArrows {
    private ForgeArrows() { }

    /** AbstractArrow's own knockback and "shot from a crossbow" flag. */
    public interface Arrow {
        int universalcraft$knockback();

        void universalcraft$setKnockback(int knockback);

        boolean universalcraft$crossbow();

        void universalcraft$setCrossbow(boolean crossbow);
    }
}

package dev.universalcraft.legacy;

/** A mod's own cause of damage. The game's causes are data now; a hit by one of these is a generic one. */
public class DamageSource {
    public final String field_76373_n;

    public DamageSource(String name) {
        this.field_76373_n = name;
    }

    public DamageSource func_76348_h() {
        return this;
    }

    public DamageSource func_151518_m() {
        return this;
    }

    public DamageSource func_76359_i() {
        return this;
    }

    public DamageSource func_76351_m() {
        return this;
    }

    public String func_76355_l() {
        return field_76373_n;
    }
}

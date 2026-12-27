package dev.universalcraft.shim;

/**
 * mantle26 (26.4): the old MobType, which 1.20.5 replaced by entity type tags. Like the old class it is a plain class
 * with five shared instances compared by identity; M26Mantle.mobType gives an entity's one (class rule in
 * mantle26-26.rules). Only the old mods' code sees these: the game itself asks the tags.
 */
public final class M26MobType {
    public static final M26MobType UNDEFINED = new M26MobType("undefined");
    public static final M26MobType UNDEAD = new M26MobType("undead");
    public static final M26MobType ARTHROPOD = new M26MobType("arthropod");
    public static final M26MobType ILLAGER = new M26MobType("illager");
    public static final M26MobType WATER = new M26MobType("water");

    private final String name;

    private M26MobType(String name) { this.name = name; }

    @Override
    public String toString() { return name; }
}

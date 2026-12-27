package dev.universalcraft.backend;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.universalcraft.api.UEntity;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.UMobGriefingEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;

/** The mob griefing question, for the mixins at the places the game asks the mobGriefing rule about an entity. */
public final class Griefing {
    private Griefing() { }

    /** The game's {@code getBoolean(key)}, with the listeners' say when the key is mobGriefing. */
    public static boolean rule(GameRules rules, GameRules.Key<GameRules.BooleanValue> key, Operation<Boolean> original, Entity entity) {
        boolean value = original.call(rules, key);
        if (key != GameRules.RULE_MOBGRIEFING || entity == null || !UEvents.heard(UMobGriefingEvent.class)) return value;
        return UEvents.post(new UMobGriefingEvent((ULevel) (Object) entity.level(), (UEntity) (Object) entity, value)).allowed();
    }
}
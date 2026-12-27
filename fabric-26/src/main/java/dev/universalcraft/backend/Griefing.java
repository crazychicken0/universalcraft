package dev.universalcraft.backend;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.universalcraft.api.UEntity;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.UMobGriefingEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

/** 26.4's mob griefing question: the game asks {@code GameRules.get(rule)}, which returns the value boxed. */
public final class Griefing {
    private Griefing() { }

    public static Object rule(GameRules rules, GameRule<?> rule, Operation<Object> original, Entity entity) {
        Object value = original.call(rules, rule);
        if (rule != GameRules.MOB_GRIEFING || entity == null || !UEvents.heard(UMobGriefingEvent.class)) return value;
        return UEvents.post(new UMobGriefingEvent((ULevel) (Object) entity.level(), (UEntity) (Object) entity, (Boolean) value)).allowed();
    }
}
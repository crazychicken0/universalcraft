package dev.universalcraft.neo;

import dev.universalcraft.api.UEntityJoinEvent;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.UInteractEvent;
import dev.universalcraft.api.ULevelEvent;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.lang.reflect.Constructor;

/**
 * NeoForge's player interaction, entity join and level events, made from the universal ones. The event classes are the
 * NeoForge jar's own, so they are made by name. Of an interaction only cancelling is taken back.
 */
public final class NeoGameEvents implements ModInitializer {
    private static final String INTERACT = "net.neoforged.neoforge.event.entity.player.PlayerInteractEvent$";
    private static final String JOIN = "net.neoforged.neoforge.event.entity.EntityJoinLevelEvent";
    private static final String LEVEL = "net.neoforged.neoforge.event.level.LevelEvent$";

    @Override
    public void onInitialize() {
        UEvents.listen(UInteractEvent.class, () -> heard(INTERACT + "RightClickBlock") || heard(INTERACT + "LeftClickBlock")
                || heard(INTERACT + "RightClickItem") || heard(INTERACT + "EntityInteract"), NeoGameEvents::interact);
        UEvents.listen(UEntityJoinEvent.class, () -> heard(JOIN), u -> {
            Event event = post(JOIN, u.entity(), u.level(), u.loaded());
            if (event instanceof ICancellableEvent c && c.isCanceled()) u.setCancelled(true);
        });
        UEvents.listen(ULevelEvent.class, () -> heard(LEVEL + "Load") || heard(LEVEL + "Unload"),
                u -> post(LEVEL + (u.loading() ? "Load" : "Unload"), u.level()));
    }

    private static void interact(UInteractEvent u) {
        InteractionHand hand = u.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        Object player = u.player(), pos = u.pos();
        Event event = switch (u.kind()) {
            case USE_BLOCK -> post(INTERACT + "RightClickBlock", player, hand, pos, u.hit());
            case USE_ITEM -> post(INTERACT + "RightClickItem", player, hand);
            case USE_ENTITY -> post(INTERACT + "EntityInteract", player, hand, u.target());
            case ATTACK_BLOCK -> {
                Class<?> action = type(INTERACT + "LeftClickBlock$Action");
                yield action == null ? null : post(INTERACT + "LeftClickBlock", player, (BlockPos) pos,
                        Direction.from3DDataValue(u.face()), action.getEnumConstants()[0]);
            }
        };
        if (event instanceof ICancellableEvent c && c.isCanceled()) u.setCancelled(true);
    }

    private static Class<?> type(String name) {
        try {
            return Class.forName(name, false, NeoGameEvents.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    private static boolean heard(String name) {
        Class<?> type = type(name);
        return type != null && NeoForge.EVENT_BUS instanceof NeoEventBus bus && bus.hears(type.asSubclass(Event.class));
    }

    /** Makes the event with its constructor of this many parameters and posts it; null if nobody listens. */
    private static Event post(String name, Object... arguments) {
        if (!heard(name)) return null;
        for (Constructor<?> constructor : type(name).getConstructors()) {
            if (constructor.getParameterCount() != arguments.length) continue;
            try {
                Event event = (Event) constructor.newInstance(arguments);
                NeoForge.EVENT_BUS.post(event);
                return event;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(name, e);
            }
        }
        throw new IllegalStateException("no constructor of " + name + " takes " + arguments.length);
    }
}

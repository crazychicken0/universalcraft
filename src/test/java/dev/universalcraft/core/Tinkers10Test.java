package dev.universalcraft.core;

import dev.universalcraft.forge.T10Living;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** tinkers10's Forge combat and living events: Forge 1.20.1's cancel/result flags and its hook helpers' returns. */
class Tinkers10Test {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        MinecraftForge.EVENT_BUS.start();
    }

    @Test
    void cancelAndResultFlagsAreForges() {
        assertTrue(new LivingDeathEvent(null, null).isCancelable());
        assertTrue(new LivingDropsEvent(null, null, new ArrayList<>(), 0, false).isCancelable());
        assertTrue(new LivingHurtEvent(null, null, 1).isCancelable());
        assertTrue(new LivingDamageEvent(null, null, 1).isCancelable());
        assertTrue(new LivingAttackEvent(null, null, 1).isCancelable());
        assertTrue(new AttackEntityEvent(null, null).isCancelable());
        assertTrue(new LivingExperienceDropEvent(null, null, 3).isCancelable());
        assertFalse(new LivingEquipmentChangeEvent(null, null, ItemStack.EMPTY, ItemStack.EMPTY).isCancelable());
        assertTrue(new MobEffectEvent.Applicable(null, null).hasResult());
        assertFalse(new MobEffectEvent.Applicable(null, null).isCancelable());
        assertFalse(new MobEffectEvent.Added(null, null, null, null).isCancelable());
        assertFalse(new MobEffectEvent.Expired(null, null).isCancelable());
        assertTrue(MobEffectEvent.Remove.class.isAnnotationPresent(net.minecraftforge.eventbus.api.Cancelable.class));
        assertTrue(new LivingEntityUseItemEvent.Start(null, ItemStack.EMPTY, 1).isCancelable());
        assertTrue(new LivingEntityUseItemEvent.Tick(null, ItemStack.EMPTY, 1).isCancelable());
        assertTrue(new LivingEntityUseItemEvent.Stop(null, ItemStack.EMPTY, 1).isCancelable());
        assertFalse(new LivingEntityUseItemEvent.Finish(null, ItemStack.EMPTY, 1, ItemStack.EMPTY).isCancelable());
        assertFalse(new LivingEvent.LivingVisibilityEvent(null, null, 1).isCancelable());
    }

    private static <T extends Event> void listen(Class<T> type, Consumer<T> body) {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, type, body);
    }

    @Test
    void hookReturnsMatchForge() {
        // hurt and damage: the listener's amount, 0 when cancelled
        listen(LivingHurtEvent.class, e -> {
            if (e.getAmount() == 7) e.setAmount(3);
            if (e.getAmount() == 9) e.setCanceled(true);
        });
        assertEquals(3, T10Living.onLivingHurt(null, null, 7));
        assertEquals(0, T10Living.onLivingHurt(null, null, 9));
        listen(LivingDamageEvent.class, e -> e.setCanceled(e.getAmount() == 9));
        assertEquals(0, T10Living.onLivingDamage(null, null, 9));
        assertEquals(4, T10Living.onLivingDamage(null, null, 4));
        // use start/tick: -1 when cancelled, else the duration
        listen(LivingEntityUseItemEvent.Start.class, e -> {
            if (e.getDuration() == 32) e.setDuration(5);
            if (e.getDuration() == 99) e.setCanceled(true);
        });
        assertEquals(5, T10Living.onItemUseStart(null, ItemStack.EMPTY, 32));
        assertEquals(-1, T10Living.onItemUseStart(null, ItemStack.EMPTY, 99));
        // finish: the result a listener sets
        ItemStack diamond = new ItemStack(Items.DIAMOND);
        listen(LivingEntityUseItemEvent.Finish.class, e -> e.setResultStack(diamond));
        assertSame(diamond, T10Living.onItemUseFinish(null, ItemStack.EMPTY, 0, new ItemStack(Items.GLASS_BOTTLE)));
        // experience: 0 when cancelled
        listen(LivingExperienceDropEvent.class, e -> {
            if (e.getOriginalExperience() == 5) e.setDroppedExperience(50);
            if (e.getOriginalExperience() == 6) e.setCanceled(true);
        });
        assertEquals(50, T10Living.getExperienceDrop(null, null, 5));
        assertEquals(0, T10Living.getExperienceDrop(null, null, 6));
        // visibility: multiplied, never below 0
        listen(LivingEvent.LivingVisibilityEvent.class, e -> e.modifyVisibility(-2));
        assertEquals(0, T10Living.getEntityVisibilityMultiplier(null, null, 0.5));
    }
}

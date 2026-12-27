// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.event;

import net.minecraft.core.RegistryAccess;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.event.entity.EntityTeleportEvent;

import java.util.List;

/**
 * Forge's helpers that build an event, post it on the Forge bus and hand it back. Only those whose events
 * UniversalCraft also posts wherever Forge's patched game did are here (see each event class).
 */
public class ForgeEventFactory {
    public static EntityTeleportEvent.TeleportCommand onEntityTeleportCommand(Entity entity, double targetX, double targetY, double targetZ) {
        EntityTeleportEvent.TeleportCommand event = new EntityTeleportEvent.TeleportCommand(entity, targetX, targetY, targetZ);
        MinecraftForge.EVENT_BUS.post(event);
        return event;
    }

    public static EntityTeleportEvent.SpreadPlayersCommand onEntityTeleportSpreadPlayersCommand(Entity entity, double targetX, double targetY, double targetZ) {
        EntityTeleportEvent.SpreadPlayersCommand event = new EntityTeleportEvent.SpreadPlayersCommand(entity, targetX, targetY, targetZ);
        MinecraftForge.EVENT_BUS.post(event);
        return event;
    }

    public static EntityTeleportEvent.EnderEntity onEnderTeleport(LivingEntity entity, double targetX, double targetY, double targetZ) {
        EntityTeleportEvent.EnderEntity event = new EntityTeleportEvent.EnderEntity(entity, targetX, targetY, targetZ);
        MinecraftForge.EVENT_BUS.post(event);
        return event;
    }

    public static EntityTeleportEvent.EnderPearl onEnderPearlLand(ServerPlayer entity, double targetX, double targetY, double targetZ, ThrownEnderpearl pearlEntity, float attackDamage, HitResult hitResult) {
        EntityTeleportEvent.EnderPearl event = new EntityTeleportEvent.EnderPearl(entity, targetX, targetY, targetZ, pearlEntity, attackDamage, hitResult);
        MinecraftForge.EVENT_BUS.post(event);
        return event;
    }

    public static EntityTeleportEvent.ChorusFruit onChorusFruitTeleport(LivingEntity entity, double targetX, double targetY, double targetZ) {
        EntityTeleportEvent.ChorusFruit event = new EntityTeleportEvent.ChorusFruit(entity, targetX, targetY, targetZ);
        MinecraftForge.EVENT_BUS.post(event);
        return event;
    }

    /** The listeners mods add for this data load (see AddReloadListenerEvent). */
    public static List<PreparableReloadListener> onResourceReload(ReloadableServerResources serverResources, RegistryAccess registryAccess,
                                                                  ICondition.IContext conditionContext) {
        AddReloadListenerEvent event = new AddReloadListenerEvent(serverResources, registryAccess, conditionContext);
        MinecraftForge.EVENT_BUS.post(event);
        return event.getListeners();
    }

    /** ExplosionEvent.Start; true if it was cancelled (posted for the game's own explosions by T7ExplosionMixin). */
    public static boolean onExplosionStart(net.minecraft.world.level.Level level, net.minecraft.world.level.Explosion explosion) {
        return MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.level.ExplosionEvent.Start(level, explosion));
    }

    /** ExplosionEvent.Detonate; the list of entities may be changed by listeners. */
    public static void onExplosionDetonate(net.minecraft.world.level.Level level, net.minecraft.world.level.Explosion explosion, List<Entity> list, double diameter) {
        MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.level.ExplosionEvent.Detonate(level, explosion, list));
    }

    /** ProjectileImpactEvent; true if it was cancelled (T7ProjectileImpactMixin posts it for the game's projectiles). */
    public static boolean onProjectileImpact(net.minecraft.world.entity.projectile.Projectile projectile, HitResult ray) {
        return MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.ProjectileImpactEvent(projectile, ray));
    }

    /** PlayerEvent.ItemCraftedEvent (T7CraftedMixin, at ResultSlot.checkTakeAchievements). */
    public static void firePlayerCraftingEvent(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack crafted, net.minecraft.world.Container craftMatrix) {
        MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent(player, crafted, craftMatrix));
    }

    /** PlayerDestroyItemEvent (T7GameModeMixin, where a tool breaks digging). */
    public static void onPlayerDestroyItem(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.InteractionHand hand) {
        MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerDestroyItemEvent(player, stack, hand));
    }

    /** ArrowNockEvent: a failed holder if cancelled, else the action listeners set (null to go on). */
    @org.jetbrains.annotations.Nullable
    public static dev.universalcraft.shim.InteractionResultHolder<net.minecraft.world.item.ItemStack> onArrowNock(net.minecraft.world.item.ItemStack item,
            net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, boolean hasAmmo) {
        net.minecraftforge.event.entity.player.ArrowNockEvent event = new net.minecraftforge.event.entity.player.ArrowNockEvent(player, item, hand, level, hasAmmo);
        if (MinecraftForge.EVENT_BUS.post(event)) return new dev.universalcraft.shim.InteractionResultHolder<>(net.minecraft.world.InteractionResult.FAIL, item);
        return event.getAction();
    }

    /** ArrowLooseEvent: -1 if cancelled, else the charge listeners set. */
    public static int onArrowLoose(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, int charge, boolean hasAmmo) {
        net.minecraftforge.event.entity.player.ArrowLooseEvent event = new net.minecraftforge.event.entity.player.ArrowLooseEvent(player, stack, level, charge, hasAmmo);
        if (MinecraftForge.EVENT_BUS.post(event)) return -1;
        return event.getCharge();
    }

    /** FurnaceFuelBurnTimeEvent: the burn time listeners settle on, starting from the stack's own (ForgeFuel). */
    public static int getItemBurnTime(net.minecraft.world.item.ItemStack itemStack, int burnTime, @org.jetbrains.annotations.Nullable net.minecraft.world.item.crafting.RecipeType<?> recipeType) {
        net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent event = new net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent(itemStack, burnTime, recipeType);
        MinecraftForge.EVENT_BUS.post(event);
        return event.getBurnTime();
    }

    /** BlockEvent.EntityPlaceEvent for a block an entity placed; true if a listener cancelled it. */
    public static boolean onBlockPlace(@org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity entity, net.minecraftforge.common.util.BlockSnapshot blockSnapshot, net.minecraft.core.Direction direction) {
        return onPlace(entity, java.util.List.of(blockSnapshot), direction);
    }

    /** BlockEvent.EntityMultiPlaceEvent; true if a listener cancelled it. */
    public static boolean onMultiBlockPlace(@org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity entity,
            List<net.minecraftforge.common.util.BlockSnapshot> blockSnapshots, net.minecraft.core.Direction direction) {
        return onPlace(entity, blockSnapshots, direction);
    }

    private static boolean onPlace(net.minecraft.world.entity.Entity entity, List<net.minecraftforge.common.util.BlockSnapshot> snapshots,
            net.minecraft.core.Direction direction) {
        net.minecraftforge.common.util.BlockSnapshot first = snapshots.get(0);
        net.minecraft.world.level.block.state.BlockState against = first.getLevel().getBlockState(first.getPos().relative(direction.getOpposite()));
        if (!(first.getLevel() instanceof net.minecraft.world.level.Level || first.getLevel() instanceof net.minecraft.server.level.WorldGenRegion)) {
            // Not a level the universal layer has a handle for (a mod's own wrapper): Forge's listeners only.
            return MinecraftForge.EVENT_BUS.post(snapshots.size() == 1
                    ? new net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent(first, against, entity)
                    : new net.minecraftforge.event.level.BlockEvent.EntityMultiPlaceEvent(snapshots, against, entity));
        }
        java.util.List<dev.universalcraft.api.UPlacedBlock> blocks = snapshots.stream().map(s -> new dev.universalcraft.api.UPlacedBlock(
                (dev.universalcraft.api.UPos) (Object) s.getPos().immutable(), (dev.universalcraft.api.UBlockState) (Object) s.getReplacedBlock(),
                (dev.universalcraft.api.UBlockState) (Object) s.getCurrentBlock(), s.getFlag())).toList();
        return dev.universalcraft.api.UEvents.post(new dev.universalcraft.api.UBlockPlaceEvent((dev.universalcraft.api.ULevel) (Object) first.getLevel(),
                blocks, (dev.universalcraft.api.UBlockState) (Object) against, (dev.universalcraft.api.UEntity) (Object) entity)).cancelled();
    }

    /** EntityMobGriefingEvent: whether the entity may change blocks, the mobGriefing rule unless a listener says. */
    public static boolean getMobGriefingEvent(net.minecraft.world.level.Level level, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity entity) {
        dev.universalcraft.api.ULevel handle = (dev.universalcraft.api.ULevel) (Object) level;
        boolean rule = dev.universalcraft.api.UEvents.host().mobGriefingRule(handle);
        if (entity == null) return rule;
        return dev.universalcraft.api.UEvents.post(new dev.universalcraft.api.UMobGriefingEvent(handle, (dev.universalcraft.api.UEntity) (Object) entity, rule)).allowed();
    }

    /** BlockEvent.CreateFluidSourceEvent: ALLOW or DENY from a listener, otherwise the fluid's own answer. */
    public static boolean canCreateFluidSource(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state, boolean def) {
        net.minecraftforge.event.level.BlockEvent.CreateFluidSourceEvent event = new net.minecraftforge.event.level.BlockEvent.CreateFluidSourceEvent(level, pos, state);
        MinecraftForge.EVENT_BUS.post(event);
        net.minecraftforge.eventbus.api.Event.Result result = event.getResult();
        return result == net.minecraftforge.eventbus.api.Event.Result.DEFAULT ? def : result == net.minecraftforge.eventbus.api.Event.Result.ALLOW;
    }

    /** client27: a mod's own use of an item (eating a pie slice from the block) finished; answers the stack that results. */
    public static net.minecraft.world.item.ItemStack onItemUseFinish(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.item.ItemStack item,
            int duration, net.minecraft.world.item.ItemStack result) {
        net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish event =
                new net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish(entity, item, duration, result);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
        return event.getResultStack();
    }
}

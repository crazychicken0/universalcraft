// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingGetProjectileEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Forge's hooks that UniversalCraft also calls at Forge's places in the game (see each event), so mods calling them
 * get the same events and results.
 */
public class ForgeHooks {
    private static final ThreadLocal<Player> craftingPlayer = new ThreadLocal<>();

    /** The fall distance and damage multiplier after LivingFallEvent, or null if it was cancelled. */
    @Nullable
    public static float[] onLivingFall(LivingEntity entity, float distance, float damageMultiplier) {
        LivingFallEvent event = new LivingFallEvent(entity, distance, damageMultiplier);
        if (MinecraftForge.EVENT_BUS.post(event)) return null;
        return new float[] {event.getDistance(), event.getDamageMultiplier()};
    }

    /** The event if the attack is a critical hit after CriticalHitEvent, or null if it is not. */
    @Nullable
    public static CriticalHitEvent getCriticalHit(Player player, Entity target, boolean vanillaCritical, float damageModifier) {
        CriticalHitEvent hitResult = new CriticalHitEvent(player, target, damageModifier, vanillaCritical);
        MinecraftForge.EVENT_BUS.post(hitResult);
        if (hitResult.getResult() == Event.Result.ALLOW || (vanillaCritical && hitResult.getResult() == Event.Result.DEFAULT)) return hitResult;
        return null;
    }


    /** Posts ShieldBlockEvent (tinkers8's T8ShieldMixin calls it as a living entity blocks with an item). */
    public static net.minecraftforge.event.entity.living.ShieldBlockEvent onShieldBlock(net.minecraft.world.entity.LivingEntity blocker, net.minecraft.world.damagesource.DamageSource source, float blocked) {
        net.minecraftforge.event.entity.living.ShieldBlockEvent event = new net.minecraftforge.event.entity.living.ShieldBlockEvent(blocker, source, blocked);
        MinecraftForge.EVENT_BUS.post(event);
        return event;
    }

    /** Posts LivingKnockBackEvent (tinkers8's T8KnockbackMixin calls it as a living entity is knocked back). */
    public static net.minecraftforge.event.entity.living.LivingKnockBackEvent onLivingKnockBack(net.minecraft.world.entity.LivingEntity target, float strength, double ratioX, double ratioZ) {
        net.minecraftforge.event.entity.living.LivingKnockBackEvent event = new net.minecraftforge.event.entity.living.LivingKnockBackEvent(target, strength, ratioX, ratioZ);
        MinecraftForge.EVENT_BUS.post(event);
        return event;
    }

    /** Runs the global loot modifiers on what a table rolled (dev.universalcraft.forge.ForgeLoot, which also calls it). */
    public static it.unimi.dsi.fastutil.objects.ObjectArrayList<ItemStack> modifyLoot(net.minecraft.resources.ResourceLocation lootTableId,
            it.unimi.dsi.fastutil.objects.ObjectArrayList<ItemStack> generatedLoot, net.minecraft.world.level.storage.loot.LootContext context) {
        return dev.universalcraft.forge.ForgeLoot.modifyLoot(lootTableId, generatedLoot, context);
    }

    /** Forge's burn time of a stack (dev.universalcraft.forge.ForgeFuel). */
    public static int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
        return dev.universalcraft.forge.ForgeFuel.burnTime(stack, recipeType);
    }

    /**
     * BlockEvent.BreakEvent for a player breaking a block (T7GameModeMixin, at ServerPlayerGameMode.destroyBlock):
     * -1 if it was cancelled, else the experience to drop on top of the block's own (see BreakEvent).
     */
    public static int onBlockBreakEvent(Level level, GameType gameType, ServerPlayer player, BlockPos pos) {
        ItemStack held = player.getMainHandItem();
        boolean refused = !held.isEmpty() && !held.canDestroyBlock(level.getBlockState(pos), level, pos, player)
                || player.blockActionRestricted(level, pos, gameType);
        dev.universalcraft.api.UBlockBreakEvent event = dev.universalcraft.api.UEvents.host().breakBlock(
                (dev.universalcraft.api.ULevel) (Object) level, (dev.universalcraft.api.UPos) (Object) pos,
                (dev.universalcraft.api.UPlayer) (Object) player, refused);
        return event.cancelled() ? -1 : event.experience();
    }

    /** CropGrowEvent.Pre: whether the plant should grow, given whether the game would. */
    public static boolean onCropsGrowPre(Level level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state, boolean def) {
        return dev.universalcraft.api.UEvents.post(new dev.universalcraft.api.UCropGrowPreEvent(
                (dev.universalcraft.api.ULevel) (Object) level, (dev.universalcraft.api.UPos) (Object) pos.immutable(),
                (dev.universalcraft.api.UBlockState) (Object) state, def)).grows();
    }

    /** CropGrowEvent.Post, after a plant has grown. */
    public static void onCropsGrowPost(Level level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        dev.universalcraft.api.UEvents.post(new dev.universalcraft.api.UCropGrowPostEvent(
                (dev.universalcraft.api.ULevel) (Object) level, (dev.universalcraft.api.UPos) (Object) pos.immutable(),
                (dev.universalcraft.api.UBlockState) (Object) state, (dev.universalcraft.api.UBlockState) (Object) level.getBlockState(pos)));
    }

    /** RightClickBlock, posted where the game starts using an item on a block (T7GameModeMixin, T7ClientInteractMixin). */
    public static PlayerInteractEvent.RightClickBlock onRightClickBlock(Player player, InteractionHand hand, BlockPos pos, BlockHitResult hitVec) {
        PlayerInteractEvent.RightClickBlock event = new PlayerInteractEvent.RightClickBlock(player, hand, pos, hitVec);
        MinecraftForge.EVENT_BUS.post(event);
        return event;
    }

    /** LeftClickBlock, posted where the server hears a digging action (T7GameModeMixin). */
    public static PlayerInteractEvent.LeftClickBlock onLeftClickBlock(Player player, BlockPos pos, Direction face, ServerboundPlayerActionPacket.Action action) {
        PlayerInteractEvent.LeftClickBlock event = new PlayerInteractEvent.LeftClickBlock(player, pos, face, PlayerInteractEvent.LeftClickBlock.Action.convert(action));
        MinecraftForge.EVENT_BUS.post(event);
        return event;
    }

    /** EntityInteract, posted where a player starts interacting with an entity (T7InteractEntityMixin); null to go on. */
    @Nullable
    public static InteractionResult onInteractEntity(Player player, Entity entity, InteractionHand hand) {
        PlayerInteractEvent.EntityInteract event = new PlayerInteractEvent.EntityInteract(player, hand, entity);
        MinecraftForge.EVENT_BUS.post(event);
        return event.isCanceled() ? event.getCancellationResult() : null;
    }

    /** EntityInteractSpecific; null to go on. The game's own interactions at a spot do not post it (see the report). */
    @Nullable
    public static InteractionResult onInteractEntityAt(Player player, Entity entity, Vec3 vec, InteractionHand hand) {
        PlayerInteractEvent.EntityInteractSpecific event = new PlayerInteractEvent.EntityInteractSpecific(player, hand, entity, vec);
        MinecraftForge.EVENT_BUS.post(event);
        return event.isCanceled() ? event.getCancellationResult() : null;
    }

    /** The ammunition a weapon uses after LivingGetProjectileEvent (T7ProjectileMixin, at the getProjectile methods). */
    public static ItemStack getProjectile(LivingEntity entity, ItemStack weapon, ItemStack ammo) {
        LivingGetProjectileEvent event = new LivingGetProjectileEvent(entity, weapon, ammo);
        MinecraftForge.EVENT_BUS.post(event);
        return event.getProjectileItemStack();
    }
    /** The player crafting on this thread, set while a crafting result's remaining items are worked out (ForgeCraftingPlayerMixin). */
    public static void setCraftingPlayer(@Nullable Player player) {
        craftingPlayer.set(player);
    }

    @Nullable
    public static Player getCraftingPlayer() {
        return craftingPlayer.get();
    }

    /**
     * The looting level for an entity's loot (tinkers9): the killer's own Looting, then LootingLevelEvent if the target
     * is a living entity. Forge's LootContext.getLootingModifier and its looting loot functions ask this.
     */
    public static int getLootingLevel(Entity target, @Nullable Entity killer, @Nullable net.minecraft.world.damagesource.DamageSource cause) {
        int looting = killer instanceof LivingEntity living ? dev.universalcraft.forge.T9Looting.vanilla(living) : 0;
        if (target instanceof LivingEntity living) looting = getLootingLevel(living, cause, looting);
        return looting;
    }

    /** Posts LootingLevelEvent (tinkers9) and returns the level listeners settle on. */
    public static int getLootingLevel(LivingEntity target, @Nullable net.minecraft.world.damagesource.DamageSource cause, int level) {
        net.minecraftforge.event.entity.living.LootingLevelEvent event = new net.minecraftforge.event.entity.living.LootingLevelEvent(target, cause, level);
        MinecraftForge.EVENT_BUS.post(event);
        return event.getLootingLevel();
    }
}
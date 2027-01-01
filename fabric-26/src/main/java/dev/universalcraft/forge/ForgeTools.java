package dev.universalcraft.forge;

import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * Forge's tool actions. Items, stacks, blocks and block states get Forge's methods through UniversalCraft's mixins;
 * vanilla axes, shovels and hoes ask the clicked block's getToolModifiedState when its class overrides it, and the
 * vanilla checks Forge turned into canPerformAction (shears, fishing rods, sword sweeps) ask the stack as well.
 * This is the 26.4 copy: axes, shovels and hoes are items with a block transformer here, and vanilla's strip and path
 * tables are data (BlockTransformers), queried here without performing the actual block replacement.
 */
public final class ForgeTools {
    /** Item.canPerformAction, added by a mixin. */
    public interface ItemAccess {
        boolean canPerformAction(ItemStack stack, ToolAction toolAction);
    }

    /** ItemStack.canPerformAction, added by a mixin. */
    public interface StackAccess {
        boolean canPerformAction(ToolAction toolAction);
    }

    /** Block.getToolModifiedState, added by a mixin. */
    public interface BlockAccess {
        @Nullable BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction toolAction, boolean simulate);
    }

    /** BlockState.getToolModifiedState, added by a mixin. */
    public interface StateAccess {
        @Nullable BlockState getToolModifiedState(UseOnContext context, ToolAction toolAction, boolean simulate);
    }

    private static final ClassValue<Boolean> OVERRIDES = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return type.getMethod("getToolModifiedState", BlockState.class, UseOnContext.class, ToolAction.class, boolean.class)
                        .getDeclaringClass() != Block.class;
            } catch (NoSuchMethodException e) {
                return false;
            }
        }
    };

    private ForgeTools() {
    }

    public static boolean canPerformAction(ItemStack stack, ToolAction action) {
        return ((StackAccess) (Object) stack).canPerformAction(action);
    }

    /**
     * Forge's defaults: what vanilla's tool classes answer. Axes, hoes, shovels, pickaxes and swords are no longer
     * classes of their own everywhere, so the game's item tags for them stand in.
     */
    public static Set<ToolAction> defaultActions(ItemStack stack) {
        Item item = stack.getItem();
        if (stack.is(ItemTags.AXES)) return ToolActions.DEFAULT_AXE_ACTIONS;
        if (stack.is(ItemTags.HOES)) return ToolActions.DEFAULT_HOE_ACTIONS;
        if (stack.is(ItemTags.SHOVELS)) return ToolActions.DEFAULT_SHOVEL_ACTIONS;
        if (stack.is(ItemTags.PICKAXES)) return ToolActions.DEFAULT_PICKAXE_ACTIONS;
        if (stack.is(ItemTags.SWORDS)) return ToolActions.DEFAULT_SWORD_ACTIONS;
        if (item instanceof ShearsItem) return ToolActions.DEFAULT_SHEARS_ACTIONS;
        if (item instanceof ShieldItem) return ToolActions.DEFAULT_SHIELD_ACTIONS;
        if (item instanceof FishingRodItem) return ToolActions.DEFAULT_FISHING_ROD_ACTIONS;
        return Set.of();
    }

    /** Forge's Block.getToolModifiedState: the vanilla tool conversions, if the stack in hand can perform the action. */
    public static @Nullable BlockState defaultModifiedState(BlockState state, UseOnContext context, ToolAction action, boolean simulate) {
        if (!canPerformAction(context.getItemInHand(), action)) return null;
        return vanillaModifiedState(state, context, action, simulate);
    }

    /** Called once the tool's own API has confirmed that the held stack supports the requested action. */
    public static @Nullable BlockState vanillaModifiedState(BlockState state, UseOnContext context, ToolAction action, boolean simulate) {
        Block block = state.getBlock();
        if (action == ToolActions.AXE_STRIP || action == ToolActions.SHOVEL_FLATTEN) {
            Level level = context.getLevel();
            boolean axe = action == ToolActions.AXE_STRIP;
            var key = axe ? BlockTransformers.AXE : BlockTransformers.SHOVEL;
            var sound = axe ? SoundEvents.AXE_STRIP : SoundEvents.SHOVEL_FLATTEN;
            var transformer = level.registryAccess().lookupOrThrow(Registries.BLOCK_TRANSFORMER).getOrThrow(key).value();
            for (var transform : transformer.transforms()) {
                if (!transform.sound().filter(sound::equals).isPresent() || transform.disallowedFaces().contains(context.getClickedFace())) continue;
                var provider = transform.blockStateProvider().value();
                var random = simulate ? net.minecraft.util.RandomSource.create(0L) : level.getRandom();
                BlockState result = provider.getOptionalState(level, random, context.getClickedPos());
                if (result != null) return result;
            }
            return null;
        }
        if (action == ToolActions.AXE_SCRAPE) return WeatheringCopper.getPrevious(state).orElse(null);
        if (action == ToolActions.AXE_WAX_OFF) {
            Block unwaxed = HoneycombItem.WAX_OFF_BY_BLOCK.get().get(block);
            return unwaxed == null ? null : unwaxed.withPropertiesOf(state);
        }
        if (action == ToolActions.HOE_TILL) {
            Level level = context.getLevel();
            if (block == Blocks.ROOTED_DIRT) {
                if (!simulate && !level.isClientSide()) {
                    Block.popResourceFromFace(level, context.getClickedPos(), context.getClickedFace(), new ItemStack(Items.HANGING_ROOTS));
                }
                return Blocks.DIRT.defaultBlockState();
            }
            if ((block == Blocks.GRASS_BLOCK || block == Blocks.DIRT_PATH || block == Blocks.DIRT || block == Blocks.COARSE_DIRT)
                    && level.getBlockState(context.getClickedPos().above()).isAir()) {
                return block == Blocks.COARSE_DIRT ? Blocks.DIRT.defaultBlockState() : Blocks.FARMLAND.defaultBlockState();
            }
        }
        return null;
    }

    /** Whether a block class overrides Forge's getToolModifiedState. */
    public static boolean overrides(Block block) {
        return OVERRIDES.get(block.getClass());
    }

    /**
     * Forge's axe, shovel and hoe use on a block whose class overrides getToolModifiedState; null leaves it to vanilla,
     * whose result for every other block is what Forge's default gives.
     */
    public static @Nullable InteractionResult useOn(Item item, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!overrides(state.getBlock())) return null;
        Player player = context.getPlayer();
        StateAccess forge = (StateAccess) state;
        if (transformer(context, BlockTransformers.AXE)) {
            if (player != null && context.getHand() == InteractionHand.MAIN_HAND && player.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS)
                    && !player.isSecondaryUseActive()) {
                return InteractionResult.PASS;
            }
            for (ToolAction action : List.of(ToolActions.AXE_STRIP, ToolActions.AXE_SCRAPE, ToolActions.AXE_WAX_OFF)) {
                BlockState changed = forge.getToolModifiedState(context, action, false);
                if (changed == null) continue;
                if (action == ToolActions.AXE_STRIP) {
                    level.playSound(player, pos, SoundEvents.AXE_STRIP.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    level.playSound(player, pos, (action == ToolActions.AXE_SCRAPE ? SoundEvents.AXE_SCRAPE : SoundEvents.AXE_WAX_OFF).value(), SoundSource.BLOCKS, 1.0F, 1.0F);
                    level.levelEvent(player, action == ToolActions.AXE_SCRAPE ? 3005 : 3004, pos, 0);
                }
                change(context, changed, true);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
        if (transformer(context, BlockTransformers.SHOVEL)) {
            if (context.getClickedFace() == Direction.DOWN) return InteractionResult.PASS;
            BlockState changed = forge.getToolModifiedState(context, ToolActions.SHOVEL_FLATTEN, false);
            if (changed != null && level.getBlockState(pos.above()).isAir()) {
                level.playSound(player, pos, SoundEvents.SHOVEL_FLATTEN.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
                change(context, changed, false);
                return InteractionResult.SUCCESS;
            }
            return state.getBlock() instanceof CampfireBlock ? null : InteractionResult.PASS;
        }
        if (transformer(context, BlockTransformers.HOE)) {
            BlockState changed = forge.getToolModifiedState(context, ToolActions.HOE_TILL, false);
            if (changed == null) return InteractionResult.PASS;
            level.playSound(player, pos, SoundEvents.HOE_TILL.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
            change(context, changed, false);
            return InteractionResult.SUCCESS;
        }
        return null;
    }

    /** Whether the stack in hand transforms blocks the way the given vanilla tool kind does. */
    private static boolean transformer(UseOnContext context, net.minecraft.resources.ResourceKey<net.minecraft.core.component.BlockTransformer> kind) {
        net.minecraft.core.Holder<net.minecraft.core.component.BlockTransformer> held = context.getItemInHand().get(DataComponents.BLOCK_TRANSFORMER);
        return held != null && held.is(kind);
    }

    private static void change(UseOnContext context, BlockState changed, boolean bothSides) {
        Level level = context.getLevel();
        if (!bothSides && level.isClientSide()) return;
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (player instanceof ServerPlayer serverPlayer) CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
        level.setBlock(pos, changed, Block.UPDATE_ALL_IMMEDIATE);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, changed));
        if (player != null) stack.hurtAndBreak(1, player, context.getHand());
    }

    /** For the vanilla checks Forge replaced with canPerformAction. */
    public static boolean orCan(boolean vanilla, ItemStack stack, ToolAction action) {
        return vanilla || canPerformAction(stack, action);
    }

}

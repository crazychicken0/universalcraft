package dev.universalcraft.shim;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** InteractionResult was an enum before 1.21.2. */
public final class WorldResults {
    private static final InteractionResult CONSUME_PARTIAL = InteractionResult.CONSUME.withoutItem();
    private static final InteractionResult SUCCESS_NO_ITEM_USED = InteractionResult.SUCCESS.withoutItem();
    private static final InteractionResult[] ALL = {InteractionResult.SUCCESS, SUCCESS_NO_ITEM_USED, InteractionResult.CONSUME, CONSUME_PARTIAL,
        InteractionResult.PASS, InteractionResult.FAIL, InteractionResult.TRY_WITH_EMPTY_HAND};
    private static final String[] NAMES = {"SUCCESS", "SUCCESS_NO_ITEM_USED", "CONSUME", "CONSUME_PARTIAL", "PASS", "FAIL", "PASS_TO_DEFAULT_BLOCK_INTERACTION"};

    private WorldResults() {}

    public static InteractionResult success(InteractionResult.Success r) { return r; }
    public static InteractionResult pass(InteractionResult.Pass r) { return r; }
    public static InteractionResult fail(InteractionResult.Fail r) { return r; }
    public static InteractionResult successNoItem() { return SUCCESS_NO_ITEM_USED; }
    public static InteractionResult consumePartial() { return CONSUME_PARTIAL; }
    public static InteractionResult tryEmptyHand() { return InteractionResult.TRY_WITH_EMPTY_HAND; }
    public static InteractionResult skipDefault() { return InteractionResult.PASS; }
    public static InteractionResult successValue() { return InteractionResult.SUCCESS; }
    public static InteractionResult consumeValue() { return InteractionResult.CONSUME; }
    public static InteractionResult failValue() { return InteractionResult.FAIL; }
    public static InteractionResult sidedSuccess(boolean client) { return client ? InteractionResult.SUCCESS : InteractionResult.CONSUME; }
    public static InteractionResult self(InteractionResult r) { return r; }

    public static boolean shouldSwing(InteractionResult r) {
        return r instanceof InteractionResult.Success s && s.swingSource() != InteractionResult.SwingSource.NONE;
    }

    public static boolean usedItem(InteractionResult r) { return r instanceof InteractionResult.Success s && s.wasItemInteraction(); }

    public static int ordinal(InteractionResult r) {
        for (int i = 0; i < ALL.length; i++) if (ALL[i] == r) return i;
        // A result with a replaced item, or one of the kinds only the game itself makes.
        if (r instanceof InteractionResult.Success s) return (shouldSwing(s) ? 0 : 2) + (s.wasItemInteraction() ? 0 : 1);
        return 4;
    }

    public static String name(InteractionResult r) { return NAMES[ordinal(r)]; }
    public static InteractionResult[] values() { return ALL.clone(); }

    public static InteractionResult valueOf(String name) {
        for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(name)) return ALL[i];
        if (name.equals("SKIP_DEFAULT_BLOCK_INTERACTION")) return InteractionResult.PASS;
        throw new IllegalArgumentException("No enum constant InteractionResult." + name);
    }

    // Item.use answered with a result and the stack to hold from then on.

    private static InteractionResultHolder<ItemStack> holder(InteractionResult r, Player player, InteractionHand hand) {
        ItemStack now = r instanceof InteractionResult.Success s ? s.heldItemTransformedTo() : null;
        return new InteractionResultHolder<>(r, now != null ? now : player.getItemInHand(hand));
    }

    public static InteractionResultHolder<ItemStack> useRet(InteractionResult r, Item item, Level level, Player player, InteractionHand hand) {
        return holder(r, player, hand);
    }

    public static InteractionResultHolder<ItemStack> stackUseRet(InteractionResult r, ItemStack stack, Level level, Player player, InteractionHand hand) {
        return holder(r, player, hand);
    }

    public static InteractionResult useBack(InteractionResultHolder<ItemStack> old, Item item, Level level, Player player, InteractionHand hand) {
        InteractionResult r = old.method_5467();
        ItemStack stack = old.method_5466();
        return r instanceof InteractionResult.Success s && stack != null && stack != player.getItemInHand(hand) ? s.heldItemTransformedTo(stack) : r;
    }
}
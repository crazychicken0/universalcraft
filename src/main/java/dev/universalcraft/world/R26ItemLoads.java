package dev.universalcraft.world;

import dev.universalcraft.shim.WorldStacks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * recipes26: Item.verifyTagAfterLoad(CompoundTag) of 1.20.1, which old items override (Tinkers' tools and parts check
 * and update their data there). 1.20.1 called it from ItemStack(CompoundTag), the constructor behind ItemStack.of:
 * every stack read from saved data or from JSON, when it had a tag. Neither network reads (FriendlyByteBuf.readItem)
 * nor copies called it. The rule in recipes26.rules renames overrides to the hook that dev.universalcraft.world.mixinr26
 * adds to Item; the ItemStack mixin calls it from the constructor every codec read goes through
 * (ItemStack(Holder, int, DataComponentPatch)) with the stack's old tag (its custom data, written back as WorldStacks
 * does), except while the stream codec reads a stack. On 26.4 recipe results are templates turned into stacks at each
 * craft through the same constructor, so a result with a tag is checked when made, where 1.20.1 checked it once when
 * the recipe was read; the check is meant to be repeatable (it updates old data to the current form).
 */
public final class R26ItemLoads {
    private R26ItemLoads() { }

    /** Added to Item; 1.20.1's own did nothing. */
    public interface TagChecks {
        void universalcraft$verifyTagAfterLoad(CompoundTag tag);
    }

    /** Adapts 1.21.1's Item field to 26.4's ItemStackTemplate field. */
    public interface CraftingRemainder {
        Item universalcraft$craftingRemainingItem();

        void universalcraft$craftingRemainingItem(Item item);
    }

    private static final ThreadLocal<int[]> NOT_LOADING = ThreadLocal.withInitial(() -> new int[1]);

    /** A stack is being made by a network read or a copy (no load in 1.20.1's terms), until {@link #notLoadingDone}. */
    public static void notLoading() {
        NOT_LOADING.get()[0]++;
    }

    public static void notLoadingDone() {
        NOT_LOADING.get()[0]--;
    }

    /** At the end of ItemStack(Holder, int, DataComponentPatch). */
    public static void made(ItemStack stack) {
        if (!stack.has(DataComponents.CUSTOM_DATA) || NOT_LOADING.get()[0] > 0) return;
        Item item = stack.getItem();
        if (!T15ItemHooks.overrides(item.getClass(), "universalcraft$verifyTagAfterLoad", Item.class, CompoundTag.class)) return;
        CompoundTag tag = WorldStacks.getTag(stack);
        if (tag != null) ((TagChecks) item).universalcraft$verifyTagAfterLoad(tag);
    }

    /** ItemStack's network codecs, made so that the stacks they read are not checked as loaded ones. */
    public static StreamCodec<RegistryFriendlyByteBuf, ItemStack> networkCodec(StreamCodec<RegistryFriendlyByteBuf, ItemStack> codec) {
        return new StreamCodec<>() {
            @Override
            public ItemStack decode(RegistryFriendlyByteBuf buf) {
                notLoading();
                try {
                    return codec.decode(buf);
                } finally {
                    notLoadingDone();
                }
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, ItemStack stack) {
                codec.encode(buf, stack);
            }
        };
    }
}

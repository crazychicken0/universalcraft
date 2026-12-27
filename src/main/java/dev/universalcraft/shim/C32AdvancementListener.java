package dev.universalcraft.shim;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.multiplayer.ClientAdvancements;
import org.jetbrains.annotations.Nullable;

/**
 * What a 1.20.1 mod's client advancement listener lists instead of ClientAdvancements.Listener ("&lt;1.20.2 implement"
 * in client32.rules), such as Mantle's BookScreen.AdvancementCache. 1.20.2 split the advancement into its holder (id
 * and value) and the tree node; the old callbacks took the advancement, which the node's advancement() is. Each one
 * first records the holder's id (C32Advancements), since old code asks an advancement for it. The old methods are
 * declared under their 1.20.1 intermediary names (fabric-26 has its own copy for 26.4's listener).
 */
public interface C32AdvancementListener extends ClientAdvancements.Listener {
    /** onUpdateAdvancementProgress(Advancement, AdvancementProgress) */
    void method_2865(Advancement advancement, AdvancementProgress progress);

    /** onSelectedTabChanged(Advancement) */
    void method_2866(@Nullable Advancement advancement);

    /** onAddAdvancementRoot(Advancement) */
    void method_723(Advancement advancement);

    /** onRemoveAdvancementRoot(Advancement) */
    void method_720(Advancement advancement);

    /** onAddAdvancementTask(Advancement) */
    void method_721(Advancement advancement);

    /** onRemoveAdvancementTask(Advancement) */
    void method_719(Advancement advancement);

    @Override
    default void onUpdateAdvancementProgress(AdvancementNode node, AdvancementProgress progress) {
        method_2865(C32Advancements.remember(node.holder()), progress);
    }

    @Override
    default void onSelectedTabChanged(@Nullable AdvancementHolder tab) {
        method_2866(tab == null ? null : C32Advancements.remember(tab));
    }

    @Override
    default void onAddAdvancementRoot(AdvancementNode node) {
        method_723(C32Advancements.remember(node.holder()));
    }

    @Override
    default void onRemoveAdvancementRoot(AdvancementNode node) {
        method_720(node.advancement());
    }

    @Override
    default void onAddAdvancementTask(AdvancementNode node) {
        method_721(C32Advancements.remember(node.holder()));
    }

    @Override
    default void onRemoveAdvancementTask(AdvancementNode node) {
        method_719(node.advancement());
    }
}

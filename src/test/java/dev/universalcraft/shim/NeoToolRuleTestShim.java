package dev.universalcraft.shim;

import net.minecraft.tags.TagKey;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.timers.TimerCallbacks;
import net.minecraft.world.level.timers.TimerQueue;

public final class NeoToolRuleTestShim {
    private NeoToolRuleTestShim() {}

    public static Tool.Rule replacement(TagKey<Block> blocks, float speed) {
        return null;
    }

    public static Registry<?> freeze(MappedRegistry<?> registry) {
        return registry;
    }

    public static <T> TimerQueue<T> timerQueue(TimerCallbacks<T> callbacks) {
        return null;
    }

    public static Object randomSequences(long seed) {
        return null;
    }

    public static Object resourceKey(ResourceKey<?> registry) {
        return null;
    }

    public static SuggestionProvider<?> summonableEntities() {
        return null;
    }
}

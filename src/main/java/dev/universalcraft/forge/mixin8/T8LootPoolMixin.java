package dev.universalcraft.forge.mixin8;

import dev.universalcraft.forge.ForgeLoot;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

/**
 * Forge's LootPool name (ForgeLoot names pools while their table loads) and its entries, which Forge mods replace
 * while tables load (Forge's access transformer made the field public and not final, as TConstruct's does).
 */
@Mixin(LootPool.class)
abstract class T8LootPoolMixin implements ForgeLoot.Pool {
    @Shadow @Final @Mutable private List<LootPoolEntryContainer> entries;
    @Unique private String universalcraft$name;

    @Override
    public String universalcraft$name() {
        return universalcraft$name;
    }

    @Override
    public void universalcraft$setName(String name) {
        universalcraft$name = name;
    }

    @Override
    public List<LootPoolEntryContainer> universalcraft$entries() {
        return entries;
    }

    @Override
    public void universalcraft$setEntries(List<LootPoolEntryContainer> entries) {
        this.entries = entries;
    }
}

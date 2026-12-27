package dev.universalcraft.b39.mixin;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Optional;

@Mixin(BlockBehaviour.Properties.class)
public interface B39BlockPropertiesAccess {
    @Accessor("id")
    ResourceKey<Block> universalcraft$id();

    @Invoker("effectiveDrops")
    Optional<ResourceKey<LootTable>> universalcraft$drops();

    @Invoker("effectiveDescriptionId")
    String universalcraft$descriptionId();
}

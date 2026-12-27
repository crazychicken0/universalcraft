package dev.universalcraft.backend;

import dev.universalcraft.api.UBlockState;
import dev.universalcraft.api.UBlockUse;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.UPlayer;
import dev.universalcraft.api.UPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.function.Consumer;

/** A block of a mod written for UniversalCraft. */
public final class NativeBlock extends Block {
    private final String mod;
    private final Consumer<UBlockUse> onUse;

    NativeBlock(BlockBehaviour.Properties properties, String mod, Consumer<UBlockUse> onUse) {
        super(properties);
        this.mod = mod;
        this.onUse = onUse;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (onUse == null) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            try {
                onUse.accept(new UBlockUse((ULevel) (Object) level, (UPos) (Object) pos.immutable(), (UBlockState) (Object) state,
                        (UPlayer) (Object) player));
            } catch (RuntimeException | Error e) {
                LoggerFactory.getLogger("UniversalCraft").error("Mod {} failed in its handler for using {}", mod, BuiltInRegistries.BLOCK.getKey(this), e);
                throw e;
            }
        }
        // The client answers the same, so that it does not also place the held block.
        return InteractionResult.SUCCESS;
    }

    /** The block itself, unless the mod ships a loot table for it. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(this);
        ResourceLocation table = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "loot_table/blocks/" + id.getPath() + ".json");
        if (params.getLevel().getServer().getResourceManager().getResource(table).isPresent()) return super.getDrops(state, params);
        return List.of(new ItemStack(this));
    }
}

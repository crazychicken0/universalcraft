package net.minecraftforge.event.entity.player;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Forge's ItemTooltipEvent: posted when a stack's tooltip lines have been made, before they are shown, so mods can add,
 * change or remove lines in the list. The player is null when there is none (for example while the game loads).
 * Posted by UniversalCraft's Client31TooltipMixin at the end of ItemStack.getTooltipLines, as Forge posted it.
 */
public class ItemTooltipEvent extends PlayerEvent {
    private final TooltipFlag flags;
    private final ItemStack itemStack;
    private final List<Component> toolTip;

    public ItemTooltipEvent(ItemStack itemStack, @Nullable Player player, List<Component> list, TooltipFlag flags) {
        super(player);
        this.itemStack = itemStack;
        this.toolTip = list;
        this.flags = flags;
    }

    /** Whether advanced tooltips (F3+H) are on. */
    public TooltipFlag getFlags() {
        return flags;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    /** The tooltip lines, which may be changed. */
    public List<Component> getToolTip() {
        return toolTip;
    }

    @Override
    @Nullable
    public Player getEntity() {
        return super.getEntity();
    }
}

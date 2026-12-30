package dev.universalcraft.legacy;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

public class PeerMenu extends AbstractContainerMenu {
    static final ThreadLocal<Integer> NEXT_ID = ThreadLocal.withInitial(() -> 0);
    private static MenuType<PeerMenu> type;

    public final Container old;

    PeerMenu(Container old) {
        super(type, NEXT_ID.get());
        this.old = old;
    }

    static void register() {
        type = Registry.register(BuiltInRegistries.MENU, Identifier.fromNamespaceAndPath("universalcraft", "legacy_menu"),
                new ExtendedMenuType<PeerMenu, Gui.Opening>((id, inventory, opening) -> Gui.clientMenu(id, inventory.player, opening), Gui.Opening.CODEC));
    }

    public static MenuType<PeerMenu> type() {
        return type;
    }

    void add(net.minecraft.world.inventory.Slot slot) {
        addSlot(slot);
    }

    boolean merge(ItemStack stack, int from, int to, boolean backwards) {
        return moveItemStackTo(stack, from, to, backwards);
    }

    void broadcast() {
        super.broadcastChanges();
    }

    @Override
    public void broadcastChanges() {
        try {
            old.func_75142_b();
        } catch (LinkageError e) {
            Legacy.linkageError("menu " + old.getClass().getName() + " broadcastChanges", e);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        try {
            return old.func_82846_b(player, index);
        } catch (LinkageError e) {
            Legacy.linkageError("menu " + old.getClass().getName() + " quickMoveStack", e);
            return ItemStack.EMPTY;
        }
    }

    @Override
    public boolean stillValid(Player player) {
        try {
            return old.func_75145_c(player);
        } catch (LinkageError e) {
            Legacy.linkageError("menu " + old.getClass().getName() + " stillValid", e);
            return false;
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        try {
            old.func_75134_a(player);
        } catch (LinkageError e) {
            Legacy.linkageError("menu " + old.getClass().getName() + " removed", e);
        }
    }
}

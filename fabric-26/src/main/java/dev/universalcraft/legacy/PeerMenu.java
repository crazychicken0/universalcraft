package dev.universalcraft.legacy;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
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
                new MenuType<PeerMenu>((id, inventory) -> {
                    throw new IllegalStateException("1.12.2 screens are not drawn yet");
                }, FeatureFlags.VANILLA_SET));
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
        old.func_75142_b();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return old.func_82846_b(player, index);
    }

    @Override
    public boolean stillValid(Player player) {
        return old.func_75145_c(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        old.func_75134_a(player);
    }
}

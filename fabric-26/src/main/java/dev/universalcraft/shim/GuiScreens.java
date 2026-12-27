package dev.universalcraft.shim;

import dev.universalcraft.gui.mixin.GuiEntryAccess;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;

/**
 * GuiScreens for 26.4. Screens no longer draw in render(graphics, mouseX, mouseY, partialTick): they record into a
 * GuiGraphicsExtractor in extractRenderState(extractor), which carries the mouse position and partial tick; the old
 * overrides are called from the new methods with those (rules in gui26.rules).
 */
public final class GuiScreens {
    private GuiScreens() {}

    public static void backgroundAlreadyDrawn(Screen screen, GuiGraphicsExtractor g) {}
    public static float partialTick(GuiGraphicsExtractor g) { return g.partialTicks(); }
    public static int mouseX(GuiGraphicsExtractor g) { return g.mouseX(); }
    public static int mouseY(GuiGraphicsExtractor g) { return g.mouseY(); }
    public static net.minecraft.client.DeltaTracker deltaTracker(GuiGraphicsExtractor g) { return g.deltaTracker(); }

    // the entry is passed as Object because AbstractSelectionList.Entry is a protected class
    public static int entryIndex(Object e) {
        AbstractSelectionList<?> list = ((GuiEntryAccess) e).universalcraft$list();
        return list == null ? -1 : list.children().indexOf(e);
    }
    public static int entryTop(Object e) { return ((GuiEntryAccess) e).universalcraft$contentY(); }
    public static int entryLeft(Object e) { return ((GuiEntryAccess) e).universalcraft$contentX(); }
    public static int entryWidth(Object e) { return ((GuiEntryAccess) e).universalcraft$contentWidth(); }
    public static int entryHeight(Object e) { return ((GuiEntryAccess) e).universalcraft$contentHeight(); }


    private static Identifier shaderTexture;
    public static void shaderTexture(int unit, Identifier texture) { if (unit == 0) shaderTexture = texture; }
    public static Identifier lastShaderTexture() { return shaderTexture; }
    public static void blendState() {}
    public static void depthState() {}

    /** Forge's AbstractContainerScreen.getMinecraft(): the screen's own minecraft field, which is the game. */
    public static net.minecraft.client.Minecraft minecraft(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
        return net.minecraft.client.Minecraft.getInstance();
    }

    /** EditBox.tick() blinked the cursor until 1.20.2; the cursor blinks by the clock since, so there is nothing to tick. */
    public static void editBoxTick(net.minecraft.client.gui.components.EditBox box) {}

    // ---- 26.4: the open screen moved from Minecraft to Minecraft.gui ----
    public static Screen screen(net.minecraft.client.Minecraft mc) { return mc.gui.screen(); }
    public static void setScreen(net.minecraft.client.Minecraft mc, Screen screen) { mc.gui.setScreen(screen); }
    /** Font.wordWrapHeight(String, width) now takes FormattedText; the String was made one the same way. */
    public static int wordWrapHeight(net.minecraft.client.gui.Font font, String text, int width) {
        return font.wordWrapHeight(net.minecraft.network.chat.FormattedText.of(text), width);
    }

    // ---- container screens and menus (26.4) ----

    /** Slot.getSlotIndex() was Forge's name for the slot's index in its container. */
    public static int slotIndex(net.minecraft.world.inventory.Slot slot) { return slot.getContainerSlot(); }

    /** Screen.init(minecraft, width, height): the screen already knows the game. */
    public static void init(Screen screen, net.minecraft.client.Minecraft mc, int width, int height) { screen.init(width, height); }

    /** The game, for old resize(minecraft, width, height) overrides. */
    public static net.minecraft.client.Minecraft game(Screen screen) { return net.minecraft.client.Minecraft.getInstance(); }

    /** Old narrationPriority() overrides were asked without a trigger; callers of the old method get the mouse's answer. */
    public static net.minecraft.client.gui.narration.NarrationTrigger anyTrigger() {
        return net.minecraft.client.gui.narration.NarrationTrigger.MOUSE;
    }

    public static boolean isHovering(AbstractContainerScreen<?> screen, net.minecraft.world.inventory.Slot slot, double mouseX, double mouseY) {
        return ((GuiContainerHooks) screen).universalcraft$isHovering(slot, mouseX, mouseY);
    }

    public static int leftPos(AbstractContainerScreen<?> screen) { return ((GuiContainerHooks) screen).universalcraft$leftPos(); }

    public static int topPos(AbstractContainerScreen<?> screen) { return ((GuiContainerHooks) screen).universalcraft$topPos(); }

    /** The slot widget showing {@code slot} on this screen, or null (also for a null slot: a click outside). */
    public static net.minecraft.client.gui.components.inventory.SlotWidget slotWidget(AbstractContainerScreen<?> screen, net.minecraft.world.inventory.Slot slot) {
        if (slot == null) return null;
        for (Object child : screen.children())
            if (child instanceof net.minecraft.client.gui.components.inventory.SlotWidget w && w.slot() == slot) return w;
        return null;
    }

    public static net.minecraft.world.inventory.Slot slotOf(net.minecraft.client.gui.components.inventory.SlotWidget widget) {
        return widget == null ? null : widget.slot();
    }

    /**
     * MenuScreens.register(type, constructor) became a client registry. Fabric keeps that registry open until mods
     * have initialised, so this works where old mods registered their screens: during client setup.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerMenuScreen(net.minecraft.world.inventory.MenuType<?> type,
                                          net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?, ?> constructor) {
        net.minecraft.resources.Identifier id = net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(type);
        if (id == null) throw new IllegalStateException("menu type not registered: " + type);
        net.minecraft.core.Registry.register((net.minecraft.core.Registry) net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
                net.minecraft.resources.ResourceKey.create(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN, id), constructor);
    }
}
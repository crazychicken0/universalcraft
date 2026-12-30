package dev.universalcraft.legacy.client;

import dev.universalcraft.legacy.PeerMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The game's screens that show a 1.12.2 one and hand it the frame, the clicks and the keys. */
final class PeerScreens {
    interface Peer {
        GuiScreen old();
    }

    static void open(GuiScreen old) {
        Minecraft.getInstance().gui.setScreen(new Plain(old));
    }

    interface Action {
        void run() throws java.io.IOException;
    }

    /** A screen that fails is reported and stays open, except on a LinkageError which closes it. */
    static void guard(GuiScreen old, String what, Action action) {
        try {
            action.run();
        } catch (LinkageError e) {
            Draw.failed(old.getClass().getName() + " " + what, e);
            if (!"closing".equals(what)) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.gui.screen() instanceof Contained && mc.player != null) mc.player.closeContainer();
                else mc.gui.setScreen(null);
            }
        } catch (Exception | AssertionError e) {
            Draw.failed(old.getClass().getName() + " " + what, e);
        }
    }

    private static void prepare(GuiScreen old, int width, int height) {
        old.field_146294_l = width;
        old.field_146295_m = height;
        old.field_146292_n.clear();
    }

    private static void frame(GuiScreen old, GuiGraphicsExtractor graphics, Runnable after) {
        Draw.begin(graphics);
        try {
            guard(old, "drawing", () -> old.func_73863_a(graphics.mouseX(), graphics.mouseY(), graphics.partialTicks()));
            after.run();
        } finally {
            Draw.end();
        }
    }

    /** LWJGL 2's numbers, which is what old screens compare a key with. */
    private static int oldKey(KeyEvent event) {
        if (event.isEscape()) return 1;
        if (event.isConfirmation()) return 28;
        if (Minecraft.getInstance().options.keyInventory.matches(event)) return 18;
        return switch (event.key()) {
            case com.mojang.blaze3d.platform.InputConstants.KEY_BACKSPACE -> 14;
            case com.mojang.blaze3d.platform.InputConstants.KEY_DELETE -> 211;
            case com.mojang.blaze3d.platform.InputConstants.KEY_LEFT -> 203;
            case com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT -> 205;
            case com.mojang.blaze3d.platform.InputConstants.KEY_UP -> 200;
            case com.mojang.blaze3d.platform.InputConstants.KEY_DOWN -> 208;
            default -> 0;
        };
    }

    private static boolean passes(GuiScreen old, String what, Action action) {
        old.passed = false;
        guard(old, what, action);
        return old.passed;
    }

    static final class Contained extends AbstractContainerScreen<PeerMenu> implements Peer {
        private final GuiContainer old;

        Contained(PeerMenu menu, Inventory inventory, Component title, GuiContainer old) {
            super(menu, inventory, title, old.field_146999_f, old.field_147000_g);
            this.old = old;
        }

        @Override
        public GuiScreen old() {
            return old;
        }

        @Override
        protected void init() {
            super.init();
            prepare(old, width, height);
            old.field_147003_i = leftPos;
            old.field_147009_r = topPos;
            guard(old, "initGui", old::func_73866_w_);
            if (leftPos != old.field_147003_i || topPos != old.field_147009_r) {
                leftPos = old.field_147003_i;
                topPos = old.field_147009_r;
                updateScreenPositions();
            }
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics) {
            boolean[] drawn = new boolean[1];
            old.slots = () -> {
                drawn[0] = true;
                extractSlots(graphics);
            };
            frame(old, graphics, () -> {
                if (!drawn[0]) extractSlots(graphics);
            });
            extractCarriedItem(graphics);
        }

        @Override
        protected void containerTick() {
            guard(old, "updateScreen", old::func_73876_c);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean again) {
            return !passes(old, "a click", () -> old.func_73864_a((int) event.x(), (int) event.y(), dev.universalcraft.shim.InputKeys.mouseButton(event))) || super.mouseClicked(event, again);
        }

        @Override
        public boolean mouseReleased(MouseButtonEvent event) {
            return !passes(old, "a click", () -> old.func_146286_b((int) event.x(), (int) event.y(), dev.universalcraft.shim.InputKeys.mouseButton(event))) || super.mouseReleased(event);
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            return !passes(old, "a key", () -> old.func_73869_a('\0', oldKey(event))) || super.keyPressed(event);
        }

        @Override
        public boolean charTyped(CharacterEvent event) {
            guard(old, "a key", () -> old.func_73869_a((char) event.codepoint(), 0));
            return true;
        }

        @Override
        public void removed() {
            guard(old, "closing", old::func_146281_b);
            super.removed();
        }
    }

    static final class Plain extends Screen implements Peer {
        private final GuiScreen old;

        Plain(GuiScreen old) {
            super(Component.empty());
            this.old = old;
        }

        @Override
        public GuiScreen old() {
            return old;
        }

        @Override
        protected void init() {
            prepare(old, width, height);
            guard(old, "initGui", old::func_73866_w_);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics) {
            super.extractRenderState(graphics);
            frame(old, graphics, () -> { });
        }

        @Override
        public void tick() {
            guard(old, "updateScreen", old::func_73876_c);
        }

        @Override
        public boolean isPauseScreen() {
            return old.func_73868_f();
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean again) {
            guard(old, "a click", () -> old.func_73864_a((int) event.x(), (int) event.y(), dev.universalcraft.shim.InputKeys.mouseButton(event)));
            return true;
        }

        @Override
        public boolean mouseReleased(MouseButtonEvent event) {
            guard(old, "a click", () -> old.func_146286_b((int) event.x(), (int) event.y(), dev.universalcraft.shim.InputKeys.mouseButton(event)));
            return true;
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            return !passes(old, "a key", () -> old.func_73869_a('\0', oldKey(event))) || super.keyPressed(event);
        }

        @Override
        public boolean charTyped(CharacterEvent event) {
            guard(old, "a key", () -> old.func_73869_a((char) event.codepoint(), 0));
            return true;
        }

        @Override
        public void removed() {
            guard(old, "closing", old::func_146281_b);
        }
    }
}

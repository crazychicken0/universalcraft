package dev.universalcraft.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.12.2's screen. It is not one of the game's screens: {@link PeerContainerScreen} or {@link PeerScreen} is, and calls
 * these methods.
 */
public class GuiScreen extends Gui {
    public Minecraft field_146297_k = Minecraft.getInstance();
    public FontRenderer field_146289_q = FontRenderer.INSTANCE;
    public RenderItem field_146296_j = RenderItem.INSTANCE;
    public int field_146294_l;
    public int field_146295_m;
    public List<GuiButton> field_146292_n = new ArrayList<>();
    private GuiButton pressed;
    /** Set where the old base class would have gone on to what the game does itself, such as closing on a key. */
    boolean passed;

    public void func_73866_w_() {
    }

    public void func_73863_a(int mouseX, int mouseY, float partialTicks) {
        for (GuiButton button : List.copyOf(field_146292_n)) button.func_191745_a(field_146297_k, mouseX, mouseY, partialTicks);
    }

    public void func_73876_c() {
    }

    public void func_146281_b() {
    }

    public boolean func_73868_f() {
        return true;
    }

    protected <T extends GuiButton> T func_189646_b(T button) {
        field_146292_n.add(button);
        return button;
    }

    protected void func_146284_a(GuiButton button) throws java.io.IOException {
    }

    protected void func_73864_a(int mouseX, int mouseY, int button) throws java.io.IOException {
        passed = true;
        if (button != 0) return;
        for (GuiButton b : List.copyOf(field_146292_n)) {
            if (!b.func_146116_c(field_146297_k, mouseX, mouseY)) continue;
            pressed = b;
            passed = false;
            b.click();
            func_146284_a(b);
        }
    }

    protected void func_146286_b(int mouseX, int mouseY, int state) {
        passed = true;
        if (pressed != null && state == 0) {
            pressed.func_146118_a(mouseX, mouseY);
            pressed = null;
        }
    }

    protected void func_146273_a(int mouseX, int mouseY, int button, long time) {
        passed = true;
    }

    protected void func_73869_a(char typed, int key) throws java.io.IOException {
        passed = true;
    }

    public void func_146276_q_() {
        // the game has darkened what is behind already
    }

    public void func_146278_c(int tint) {
        func_146276_q_();
    }

    protected void func_146285_a(ItemStack stack, int x, int y) {
        if (Draw.graphics != null) Draw.graphics.setTooltipForNextFrame(Minecraft.getInstance().font, stack, x, y);
    }

    public void func_146279_a(String text, int x, int y) {
        func_146283_a(List.of(text), x, y);
    }

    public void func_146283_a(List<String> lines, int x, int y) {
        if (Draw.graphics == null || lines.isEmpty()) return;
        List<net.minecraft.util.FormattedCharSequence> text = new ArrayList<>();
        for (String line : lines) text.add(net.minecraft.network.chat.Component.literal(line).getVisualOrderText());
        Draw.graphics.setTooltipForNextFrame(Minecraft.getInstance().font, text, x, y);
    }

    public static boolean func_146272_n() {
        return Minecraft.getInstance().hasShiftDown();
    }

    public static boolean func_146271_m() {
        return Minecraft.getInstance().hasControlDown();
    }
}

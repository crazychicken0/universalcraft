package dev.universalcraft.legacy.client;

/** 1.12.2's one-line text box. */
public class GuiTextField extends Gui {
    public int field_146209_f;
    public int field_146210_g;
    public int field_146218_h;
    public int field_146219_i;
    private final int id;
    private String text = "";
    private int max = 32;
    private boolean focused;
    private boolean border = true;
    private boolean visible = true;
    private boolean enabled = true;
    private int color = 0xE0E0E0;

    public GuiTextField(int id, FontRenderer font, int x, int y, int width, int height) {
        this.id = id;
        field_146209_f = x;
        field_146210_g = y;
        field_146218_h = width;
        field_146219_i = height;
    }

    public String func_146179_b() {
        return text;
    }

    public void func_146180_a(String value) {
        text = value.length() > max ? value.substring(0, max) : value;
    }

    public void func_146191_b(String typed) {
        func_146180_a(text + typed);
    }

    public void func_146203_f(int length) {
        max = length;
        func_146180_a(text);
    }

    public void func_146195_b(boolean focus) {
        focused = focus;
    }

    public boolean func_146206_l() {
        return focused;
    }

    public void func_146185_a(boolean drawn) {
        border = drawn;
    }

    public void func_146189_e(boolean shown) {
        visible = shown;
    }

    public void func_146184_c(boolean on) {
        enabled = on;
    }

    public void func_146193_g(int textColor) {
        color = textColor;
    }

    public int func_175206_d() {
        return id;
    }

    public void func_146178_a() {
    }

    public void func_146194_f() {
        if (!visible) return;
        if (border) {
            func_73734_a(field_146209_f - 1, field_146210_g - 1, field_146209_f + field_146218_h + 1, field_146210_g + field_146219_i + 1, 0xFFA0A0A0);
            func_73734_a(field_146209_f, field_146210_g, field_146209_f + field_146218_h, field_146210_g + field_146219_i, 0xFF000000);
        }
        int x = border ? field_146209_f + 4 : field_146209_f;
        int y = border ? field_146210_g + (field_146219_i - 8) / 2 : field_146210_g;
        FontRenderer.INSTANCE.func_175063_a(focused ? text + "_" : text, x, y, color);
    }

    public boolean func_146201_a(char typed, int key) {
        if (!focused || !enabled) return false;
        if (key == 14) {
            if (!text.isEmpty()) text = text.substring(0, text.length() - 1);
            return true;
        }
        if (typed < 32 || typed == 127) return false;
        func_146191_b(String.valueOf(typed));
        return true;
    }

    public boolean func_146192_a(int mouseX, int mouseY, int button) {
        boolean over = mouseX >= field_146209_f && mouseY >= field_146210_g && mouseX < field_146209_f + field_146218_h && mouseY < field_146210_g + field_146219_i;
        focused = over;
        return over;
    }
}

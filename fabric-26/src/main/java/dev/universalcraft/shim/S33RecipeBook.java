package dev.universalcraft.shim;

import dev.universalcraft.screens33.RecipeBookClient;
import dev.universalcraft.screens33.RecipeBooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Set;

/**
 * RecipeBookComponent of before 1.21.2, for the screen of a mod's machine (class rule in screens33-26.rules). 26.4's book
 * works on recipe displays and cannot be extended by the old subclasses, so this draws its own: the player's unlocked
 * recipes of the machine, twenty to a page, those the inventory can make marked; a click puts one into the machine
 * (with shift as often as possible), and one that cannot be made is shown in the grid instead. There are no category
 * tabs and no search. A mod that registered no recipe book categories keeps its book closed, which is logged once.
 */
public class S33RecipeBook implements Renderable, GuiEventListener, NarratableEntry {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("textures/gui/recipe_book.png");
    private static final int PANEL_WIDTH = 147;
    private static final int PANEL_HEIGHT = 166;
    private static final int PER_PAGE = 20;
    private static boolean said;

    protected Minecraft minecraft;
    protected RecipeBookMenu menu;
    protected int width;
    protected int height;

    private boolean tooNarrow;
    private boolean visible;
    private Set<Identifier> types = Set.of();
    private List<RecipeBooks.Entry> entries = List.of();
    private RecipeBooks.Entry ghost;
    private int page;
    private int sinceAsked;

    public S33RecipeBook() {
    }

    public void init(int width, int height, Minecraft minecraft, boolean tooNarrow, RecipeBookMenu menu) {
        this.width = width;
        this.height = height;
        this.minecraft = minecraft;
        this.menu = menu;
        this.tooNarrow = tooNarrow;
        this.types = RecipeBookClient.types(menu);
        if (types.isEmpty() && !said) {
            said = true;
            LoggerFactory.getLogger("UniversalCraft").warn("UniversalCraft: {} has no recipe book categories; its recipe book "
                    + "stays closed", getClass().getName());
        }
        this.visible = !types.isEmpty() && RecipeBookClient.isOpen(menu);
        if (visible) ask();
    }

    private void ask() {
        sinceAsked = 0;
        RecipeBookClient.requestList(menu, types);
    }

    /** The server's answer. */
    public void universalcraft$show(int containerId, List<RecipeBooks.Entry> unlocked) {
        if (menu == null || menu.containerId != containerId) return;
        entries = unlocked;
        page = Math.min(page, pages() - 1);
    }

    private int pages() {
        return Math.max(1, (entries.size() + PER_PAGE - 1) / PER_PAGE);
    }

    public int updateScreenPosition(int width, int imageWidth) {
        return visible && !tooNarrow ? 177 + (width - imageWidth - 200) / 2 : (width - imageWidth) / 2;
    }

    public void toggleVisibility() {
        setVisible(!visible);
    }

    public boolean isVisible() {
        return visible;
    }

    protected void setVisible(boolean value) {
        if (menu == null || types.isEmpty()) return;
        visible = value;
        ghost = null;
        RecipeBookClient.setOpen(menu, value);
        if (value) ask();
    }

    public void tick() {
        // Recipes unlock while the screen is open (a finished meal is taken out), so the list is asked for again.
        if (visible && ++sinceAsked >= 20) ask();
    }

    public void recipesUpdated() {
        if (visible) ask();
    }

    public void slotClicked(Slot slot) {
        ghost = null;
    }

    // ---- where things are

    private int left() {
        return (width - PANEL_WIDTH) / 2 - (tooNarrow ? 0 : 86);
    }

    private int top() {
        return (height - PANEL_HEIGHT) / 2;
    }

    private RecipeBooks.Entry at(double x, double y) {
        for (int i = 0; i < PER_PAGE; i++) {
            int bx = left() + 11 + 25 * (i % 5), by = top() + 31 + 25 * (i / 5);
            if (x >= bx && x < bx + 25 && y >= by && y < by + 25) {
                int index = page * PER_PAGE + i;
                return index < entries.size() ? entries.get(index) : null;
            }
        }
        return null;
    }

    private static boolean within(double x, double y, int bx, int by, int w, int h) {
        return x >= bx && x < bx + w && y >= by && y < by + h;
    }

    // ---- drawing

    /** Whether the inventory and the grid together hold the ingredients. */
    private boolean craftable(List<Ingredient> ingredients) {
        StackedItemContents have = new StackedItemContents();
        minecraft.player.getInventory().fillStackedContents(have);
        if (menu instanceof S33RecipeBookMenu m) m.universalcraft$grid().forEach(s -> have.accountSimpleStack(s.getItem()));
        return have.canCraft(ingredients, item -> { });
    }

    private void sprite(GuiGraphicsExtractor graphics, String name, int x, int y, int w, int h) {
        graphics.blitSprite(GuiBlend.textured(), Identifier.withDefaultNamespace("recipe_book/" + name), x, y, w, h);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        if (!visible) return;
        int x = left(), y = top(), mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        graphics.blit(GuiBlend.textured(), BACKGROUND, x, y, 1, 1, PANEL_WIDTH, PANEL_HEIGHT, 256, 256);
        graphics.centeredText(minecraft.font, Component.translatable("gui.recipebook.toggleRecipes.all"),
                x + PANEL_WIDTH / 2, y + 14, 0xFFFFFFFF);
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < entries.size(); i++) {
            RecipeBooks.Entry entry = entries.get(page * PER_PAGE + i);
            int bx = x + 11 + 25 * (i % 5), by = y + 31 + 25 * (i / 5);
            sprite(graphics, craftable(entry.ingredients()) ? "slot_craftable" : "slot_uncraftable", bx, by, 24, 24);
            graphics.fakeItem(entry.result(), bx + 4, by + 4);
        }
        if (pages() > 1) {
            graphics.centeredText(minecraft.font, Component.literal((page + 1) + "/" + pages()), x + 73, y + 141, 0xFFFFFFFF);
            if (page > 0) {
                sprite(graphics, within(mouseX, mouseY, x + 38, y + 137, 12, 17) ? "page_backward_highlighted" : "page_backward",
                        x + 38, y + 137, 12, 17);
            }
            if (page < pages() - 1) {
                sprite(graphics, within(mouseX, mouseY, x + 93, y + 137, 12, 17) ? "page_forward_highlighted" : "page_forward",
                        x + 93, y + 137, 12, 17);
            }
        }
    }

    public void renderGhostRecipe(GuiGraphicsExtractor graphics, int left, int top, boolean large, float partialTick) {
        if (ghost == null || !(menu instanceof S33RecipeBookMenu m)) return;
        List<Slot> grid = m.universalcraft$grid();
        for (int i = 0; i < ghost.ingredients().size() && i < grid.size(); i++) {
            Slot slot = grid.get(i);
            if (slot.hasItem()) continue;
            int x = left + slot.x, y = top + slot.y;
            graphics.fill(x, y, x + 16, y + 16, 0x60FF0000);
            var item = ghost.ingredients().get(i).items().findFirst();
            item.ifPresent(h -> graphics.fakeItem(new ItemStack(h), x, y));
            graphics.fill(x, y, x + 16, y + 16, 0x30FFFFFF);
        }
    }

    public void renderTooltip(GuiGraphicsExtractor graphics, int left, int top, int mouseX, int mouseY) {
        if (!visible) return;
        RecipeBooks.Entry entry = at(mouseX, mouseY);
        if (entry != null && !entry.result().isEmpty()) {
            graphics.setTooltipForNextFrame(minecraft.font, entry.result(), mouseX, mouseY);
        }
    }

    // ---- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (!visible || minecraft.player.isSpectator()) return false;
        double x = event.x(), y = event.y();
        if (page > 0 && within(x, y, left() + 38, top() + 137, 12, 17)) {
            page--;
            return true;
        }
        if (page < pages() - 1 && within(x, y, left() + 93, top() + 137, 12, 17)) {
            page++;
            return true;
        }
        RecipeBooks.Entry entry = at(x, y);
        if (entry == null) return false;
        ghost = craftable(entry.ingredients()) ? null : entry;
        RecipeBookClient.requestPlace(menu, entry.id(), event.hasShiftDown());
        return true;
    }

    /** A click on the open book is not a click outside the screen, which would throw the carried stack away. */
    public boolean hasClickedOutside(double x, double y, int left, int top, int imageWidth, int imageHeight, int button) {
        return !visible || !within(x, y, left(), top(), PANEL_WIDTH, PANEL_HEIGHT);
    }

    @Override
    public void setFocused(boolean focused) {
    }

    @Override
    public boolean isFocused() {
        return false;
    }

    @Override
    public NarrationPriority narrationPriority(net.minecraft.client.gui.narration.NarrationTrigger trigger) {
        return NarrationPriority.NONE;
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
    }
}

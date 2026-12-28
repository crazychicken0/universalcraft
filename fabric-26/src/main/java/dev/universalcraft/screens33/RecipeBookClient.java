package dev.universalcraft.screens33;

import dev.universalcraft.forge.ForgeMods;
import dev.universalcraft.shim.S33RecipeUpdateListener;
import io.netty.buffer.Unpooled;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.client.event.RegisterRecipeBookCategoriesEvent;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** The client half of {@link RecipeBooks}: which recipes a machine's book is for, its requests, and which are open. */
public final class RecipeBookClient {
    private static Map<String, Set<Identifier>> types;
    private static Set<String> open;

    private RecipeBookClient() { }

    /**
     * The recipe types the menu's mod gave a place in a recipe book (Forge's RegisterRecipeBookCategoriesEvent, posted
     * when the first book is made). Empty: the mod registered none, and its book stays closed.
     */
    public static Set<Identifier> types(AbstractContainerMenu menu) {
        if (types == null) {
            types = new HashMap<>();
            List<Map.Entry<String, RegisterRecipeBookCategoriesEvent>> events = new ArrayList<>();
            try {
                ForgeMods.post(mod -> {
                    RegisterRecipeBookCategoriesEvent event = new RegisterRecipeBookCategoriesEvent();
                    events.add(Map.entry(mod.getModId(), event));
                    return event;
                });
            } catch (RuntimeException e) {
                LoggerFactory.getLogger("UniversalCraft").error("UniversalCraft: recipe book categories", e);
            }
            for (var entry : events) {
                for (RecipeType<?> type : entry.getValue().types()) {
                    Identifier id = BuiltInRegistries.RECIPE_TYPE.getKey(type);
                    if (id != null) types.computeIfAbsent(entry.getKey(), k -> new LinkedHashSet<>()).add(id);
                }
            }
        }
        Identifier id = BuiltInRegistries.MENU.getKey(menu.getType());
        return id == null ? Set.of() : types.getOrDefault(id.getNamespace(), Set.of());
    }

    public static void requestList(AbstractContainerMenu menu, Set<Identifier> wanted) {
        RegistryFriendlyByteBuf out = buffer();
        if (out == null) return;
        out.writeByte(RecipeBooks.LIST);
        out.writeVarInt(menu.containerId);
        out.writeVarInt(wanted.size());
        wanted.forEach(out::writeIdentifier);
        RecipeBooks.toServer(out);
    }

    public static void requestPlace(AbstractContainerMenu menu, Identifier recipe, boolean all) {
        RegistryFriendlyByteBuf out = buffer();
        if (out == null) return;
        out.writeByte(RecipeBooks.PLACE);
        out.writeVarInt(menu.containerId);
        out.writeIdentifier(recipe);
        out.writeBoolean(all);
        RecipeBooks.toServer(out);
    }

    private static RegistryFriendlyByteBuf buffer() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? null : new RegistryFriendlyByteBuf(Unpooled.buffer(), mc.level.registryAccess());
    }

    static void receive(RegistryFriendlyByteBuf in) {
        int containerId = in.readVarInt();
        List<RecipeBooks.Entry> entries = new ArrayList<>();
        for (int n = in.readVarInt(); n > 0; n--) {
            Identifier id = in.readIdentifier();
            ItemStack result = ItemStack.OPTIONAL_STREAM_CODEC.decode(in);
            List<Ingredient> ingredients = new ArrayList<>();
            for (int k = in.readVarInt(); k > 0; k--) ingredients.add(Ingredient.CONTENTS_STREAM_CODEC.decode(in));
            entries.add(new RecipeBooks.Entry(id, result, ingredients));
        }
        if (Minecraft.getInstance().gui.screen() instanceof S33RecipeUpdateListener screen) {
            screen.getRecipeBookComponent().universalcraft$show(containerId, entries);
        }
    }

    // ---- which machines' books are open, kept between sessions in a file of its own (the game's books are not touched)

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("universalcraft-recipebooks.txt");
    }

    private static Set<String> open() {
        if (open == null) {
            open = new TreeSet<>();
            try {
                if (Files.exists(file())) open.addAll(Files.readAllLines(file()));
            } catch (IOException e) {
                LoggerFactory.getLogger("UniversalCraft").warn("UniversalCraft: cannot read {}: {}", file(), e.toString());
            }
        }
        return open;
    }

    public static boolean isOpen(AbstractContainerMenu menu) {
        return open().contains(String.valueOf(BuiltInRegistries.MENU.getKey(menu.getType())));
    }

    public static void setOpen(AbstractContainerMenu menu, boolean value) {
        String key = String.valueOf(BuiltInRegistries.MENU.getKey(menu.getType()));
        if (!(value ? open().add(key) : open().remove(key))) return;
        try {
            Files.createDirectories(file().getParent());
            Files.write(file(), open());
        } catch (IOException e) {
            LoggerFactory.getLogger("UniversalCraft").warn("UniversalCraft: cannot write {}: {}", file(), e.toString());
        }
    }
}

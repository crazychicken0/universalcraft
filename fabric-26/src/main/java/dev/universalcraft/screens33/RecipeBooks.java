package dev.universalcraft.screens33;

import dev.universalcraft.forge.ForgeNetwork;
import dev.universalcraft.shim.OldRecipe;
import dev.universalcraft.shim.S33RecipeBookMenu;
import io.netty.buffer.Unpooled;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.network.NetworkDirection;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The recipe book of a 1.20.1 mod's machine (S33RecipeBook). The client has no recipes since 1.21.2, so it asks the
 * server for the player's unlocked recipes of the machine's recipe types, and asks it to put one into the machine.
 * Only the menu the player has open is served, and only recipe types of the mod that menu belongs to.
 */
public final class RecipeBooks implements ModInitializer {
    static final int LIST = 0;
    static final int PLACE = 1;

    private static ForgeNetwork.Channel channel;

    /** One unlocked recipe: what it makes and what goes in. */
    public record Entry(Identifier id, ItemStack result, List<Ingredient> ingredients) { }

    @Override
    public void onInitialize() {
        if (!FabricLoader.getInstance().isModLoaded("fabric-networking-api-v1")) return;
        channel = ForgeNetwork.open(Identifier.fromNamespaceAndPath("universalcraft", "recipe_book"), RecipeBooks::receive);
    }

    private static void receive(byte[] data, NetworkDirection direction, ServerPlayer sender, RegistryAccess registries) {
        RegistryFriendlyByteBuf in = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data), registries);
        if (direction != NetworkDirection.PLAY_TO_SERVER) {
            RecipeBookClient.receive(in);
            return;
        }
        int what = in.readByte();
        int containerId = in.readVarInt();
        if (what == LIST) {
            List<Identifier> types = new ArrayList<>();
            for (int n = Math.min(in.readVarInt(), 64); n > 0; n--) types.add(in.readIdentifier());
            byte[] list = answer(sender, containerId, Set.copyOf(types));
            if (list != null) channel.toPlayer(sender, list);
        } else if (what == PLACE) {
            place(sender, containerId, in.readIdentifier(), in.readBoolean());
        }
    }

    /** Ticks between two answers for one menu: the list is made from all recipes. */
    private static final int BETWEEN = 10;

    /**
     * The list to send for a request, or null: the menu was asked for less than half a second ago, or what it would be
     * told is what it was told before.
     */
    public static byte[] answer(ServerPlayer player, int containerId, Set<Identifier> types) {
        S33RecipeBookMenu menu = open(player, containerId);
        if (menu == null) return null;
        long now = player.level().getGameTime();
        if (menu.universalcraft$listSent != null && now - menu.universalcraft$askedAt < BETWEEN) return null;
        menu.universalcraft$askedAt = now;
        List<Entry> entries = entries(player, containerId, types);
        RegistryFriendlyByteBuf out = new RegistryFriendlyByteBuf(Unpooled.buffer(), player.level().registryAccess());
        out.writeVarInt(containerId);
        out.writeVarInt(entries.size());
        for (Entry entry : entries) {
            out.writeIdentifier(entry.id());
            ItemStack.OPTIONAL_STREAM_CODEC.encode(out, entry.result());
            out.writeVarInt(entry.ingredients().size());
            entry.ingredients().forEach(i -> Ingredient.CONTENTS_STREAM_CODEC.encode(out, i));
        }
        byte[] list = bytes(out);
        if (java.util.Arrays.equals(list, menu.universalcraft$listSent)) return null;
        menu.universalcraft$listSent = list;
        return list;
    }

    static byte[] bytes(RegistryFriendlyByteBuf buffer) {
        byte[] data = new byte[buffer.readableBytes()];
        buffer.readBytes(data);
        return data;
    }

    static void toServer(RegistryFriendlyByteBuf buffer) {
        if (channel != null && channel.canSendToServer()) channel.toServer(bytes(buffer));
    }

    private static S33RecipeBookMenu open(ServerPlayer player, int containerId) {
        return player.containerMenu instanceof S33RecipeBookMenu menu && menu.containerId == containerId
                && !player.isSpectator() && menu.stillValid(player) ? menu : null;
    }

    private static boolean ofMenusMod(S33RecipeBookMenu menu, Identifier recipeType) {
        Identifier type = BuiltInRegistries.MENU.getKey(menu.getType());
        return type != null && recipeType != null && type.getNamespace().equals(recipeType.getNamespace());
    }

    /** The unlocked recipes of these types, for the menu the player has open. */
    public static List<Entry> entries(ServerPlayer player, int containerId, Set<Identifier> types) {
        S33RecipeBookMenu menu = open(player, containerId);
        List<Entry> out = new ArrayList<>();
        if (menu == null) return out;
        RecipeManager recipes = player.level().getServer().getRecipeManager();
        for (RecipeHolder<?> holder : recipes.getRecipes()) {
            Recipe<?> recipe = holder.value();
            Identifier type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
            if (!types.contains(type) || !ofMenusMod(menu, type) || !player.getRecipeBook().contains(holder.id())
                    || recipe.placementInfo().isImpossibleToPlace()) continue;
            ItemStack result = recipe instanceof OldRecipe<?> old ? OldRecipe.oldResult(old, player.level().registryAccess())
                    : ItemStack.EMPTY;
            out.add(new Entry(holder.id().identifier(), result.copy(), recipe.placementInfo().ingredients()));
        }
        out.sort(java.util.Comparator.comparing(e -> e.id().toString()));
        return out;
    }

    /** Puts an unlocked recipe's ingredients into the open menu; false if it is not one the player may place there. */
    public static boolean place(ServerPlayer player, int containerId, Identifier id, boolean all) {
        S33RecipeBookMenu menu = open(player, containerId);
        if (menu == null) return false;
        ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, id);
        RecipeHolder<?> holder = player.level().getServer().getRecipeManager().byKey(key).orElse(null);
        if (holder == null || !player.getRecipeBook().contains(key)
                || !ofMenusMod(menu, BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType()))) return false;
        menu.handlePlacement(all, player.getAbilities().instabuild, holder, player.level(), player.getInventory());
        menu.broadcastChanges();
        return true;
    }
}

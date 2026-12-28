package dev.universalcraft.shim;

import net.minecraft.world.item.crafting.RecipeManager;

/** The recipes of a client that joined a server elsewhere. On 26.4 the server sends them (fabric-26 has that class). */
public final class ClientRecipes {
    private ClientRecipes() { }

    public static RecipeManager current() {
        throw new UnsupportedOperationException("since Minecraft 1.21.2 servers do not send their recipes, which this mod needs");
    }
}

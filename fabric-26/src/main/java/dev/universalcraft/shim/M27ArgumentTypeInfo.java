package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.network.FriendlyByteBuf;

/**
 * mantle27 (26.4): the old ArgumentTypeInfo (class rule in mantle27-26.rules), as mods implement it. 26.4 has no
 * commands.synchronization package: every argument the server sends is a SerializableArgument of a registered
 * SerializableArgument.Type. A mod's info registered into the command argument type registry is held there as the
 * Type made for it ({@link M27Arguments#typeOf}, through RegistryValues), and its raw argument types, once their class is
 * registered ({@link M27ArgumentTypeInfos#registerByClass}), are wrapped with that type where the game builds the
 * command tree it sends (M27SuggestionTreeMixin). The template is what goes over the network, as in the old game.
 */
public interface M27ArgumentTypeInfo<A extends ArgumentType<?>, T extends M27ArgumentTypeInfo.Template<A>> {
    void serializeToNetwork(T template, FriendlyByteBuf buf);

    T deserializeFromNetwork(FriendlyByteBuf buf);

    void serializeToJson(T template, JsonObject json);

    T unpack(A argument);

    /** The old ArgumentTypeInfo.Template: an argument's settings, without its game objects. */
    interface Template<A extends ArgumentType<?>> {
        A instantiate(CommandBuildContext context);

        M27ArgumentTypeInfo<A, ?> type();
    }
}

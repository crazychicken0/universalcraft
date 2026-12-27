package dev.universalcraft.client28;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.RedirectModifier;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Forge's client commands on Fabric API's. Forge mods register them in RegisterClientCommandsEvent into a dispatcher over
 * CommandSourceStack and run with Forge's client source, a CommandSourceStack of the local player. Fabric API's client
 * dispatcher is over FabricClientCommandSource. So the event's tree is copied node by node into Fabric's: each command,
 * requirement, suggestion provider and redirect modifier of the copy calls the mod's own with the context and source
 * converted, by {@link ClientCommandSource}, to what Forge would have passed (CommandContext.copyFor keeps the parsed
 * arguments). Argument types are kept as they are; they do not depend on the source. A redirect modifier's sources are
 * converted back; one that returns sources it did not get cannot be, and fails the command with an exception.
 */
public final class ClientCommands {
    private ClientCommands() {
    }

    /** Fabric API's ClientCommandRegistrationCallback. */
    public static void register(CommandDispatcher<FabricClientCommandSource> fabric, CommandBuildContext context) {
        CommandDispatcher<CommandSourceStack> forge = new CommandDispatcher<>();
        MinecraftForge.EVENT_BUS.post(new RegisterClientCommandsEvent(forge, context));
        copy(forge, fabric, ClientCommandSource::new, s -> s instanceof ClientCommandSource c ? c.fabric() : null);
    }

    /** Copies the commands of {@code from} into {@code to}, whose sources {@code source} turns into those of {@code from}. */
    public static <S, T> void copy(CommandDispatcher<S> from, CommandDispatcher<T> to, Function<T, S> source, Function<S, T> back) {
        Map<CommandNode<S>, CommandNode<T>> done = new IdentityHashMap<>();
        done.put(from.getRoot(), to.getRoot());
        for (CommandNode<S> child : from.getRoot().getChildren()) to.getRoot().addChild(convert(child, done, source, back));
    }

    private static <S, T> CommandNode<T> convert(CommandNode<S> node, Map<CommandNode<S>, CommandNode<T>> done, Function<T, S> source, Function<S, T> back) {
        CommandNode<T> made = done.get(node);
        if (made != null) return made;
        // Brigadier's builders cannot make a node that redirects to itself.
        if (node.getRedirect() == node) throw new IllegalArgumentException("a client command node that redirects to itself: " + node.getName());
        // A redirect to one of the node's parents finds it in done; any other target is made first.
        CommandNode<T> redirect = node.getRedirect() == null ? null : convert(node.getRedirect(), done, source, back);
        Command<T> command = command(node.getCommand(), source);
        Predicate<T> requirement = requirement(node.getRequirement(), source);
        RedirectModifier<T> modifier = modifier(node.getRedirectModifier(), source, back);
        if (node instanceof LiteralCommandNode<S> literal) {
            made = new LiteralCommandNode<>(literal.getLiteral(), command, requirement, redirect, modifier, node.isFork());
        } else if (node instanceof ArgumentCommandNode<S, ?> argument) {
            made = argument(argument, command, requirement, redirect, modifier, suggestions(argument.getCustomSuggestions(), source));
        } else {
            throw new IllegalArgumentException("a client command node of unknown kind " + node.getClass().getName());
        }
        done.put(node, made);
        for (CommandNode<S> child : node.getChildren()) made.addChild(convert(child, done, source, back));
        return made;
    }

    private static <S, T, A> ArgumentCommandNode<T, A> argument(ArgumentCommandNode<S, A> node, Command<T> command, Predicate<T> requirement,
            CommandNode<T> redirect, RedirectModifier<T> modifier, SuggestionProvider<T> suggestions) {
        return new ArgumentCommandNode<>(node.getName(), node.getType(), command, requirement, redirect, modifier, node.isFork(), suggestions);
    }

    /** The context the mod's code expects: the same parse, with the source converted. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static <S, T> CommandContext<S> context(CommandContext<T> context, Function<T, S> source) {
        return ((CommandContext) context).copyFor(source.apply(context.getSource()));
    }

    private static <S, T> Command<T> command(Command<S> command, Function<T, S> source) {
        return command == null ? null : context -> command.run(context(context, source));
    }

    private static <S, T> Predicate<T> requirement(Predicate<S> requirement, Function<T, S> source) {
        return t -> requirement.test(source.apply(t));
    }

    private static <S, T> SuggestionProvider<T> suggestions(SuggestionProvider<S> provider, Function<T, S> source) {
        return provider == null ? null : (context, builder) -> provider.getSuggestions(context(context, source), builder);
    }

    private static <S, T> RedirectModifier<T> modifier(RedirectModifier<S> modifier, Function<T, S> source, Function<S, T> back) {
        if (modifier == null) return null;
        return context -> {
            Collection<S> got = modifier.apply(context(context, source));
            List<T> out = new ArrayList<>(got.size());
            for (S s : got) {
                T t = back.apply(s);
                if (t == null) throw new IllegalStateException("a client command's redirect returned a source it was not given: " + s);
                out.add(t);
            }
            return out;
        };
    }
}

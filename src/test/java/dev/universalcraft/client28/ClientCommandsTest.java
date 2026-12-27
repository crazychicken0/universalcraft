package dev.universalcraft.client28;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Forge client commands copied into a dispatcher over another source type (see ClientCommands). */
class ClientCommandsTest {
    @Test
    void theCopyRunsTheModsCodeWithConvertedSourcesAndTheSameParse() throws CommandSyntaxException {
        List<String> seen = new ArrayList<>();
        CommandDispatcher<String> forge = new CommandDispatcher<>();
        LiteralCommandNode<String> a = forge.register(LiteralArgumentBuilder.<String>literal("a")
                .requires(s -> !s.equals("deny"))
                .then(RequiredArgumentBuilder.<String, Integer>argument("n", IntegerArgumentType.integer())
                        .suggests((context, builder) -> builder.suggest(context.getSource()).buildFuture())
                        .executes(context -> {
                            seen.add(context.getSource() + ":" + IntegerArgumentType.getInteger(context, "n"));
                            return 1;
                        })));
        forge.register(LiteralArgumentBuilder.<String>literal("b").redirect(a));
        forge.register(LiteralArgumentBuilder.<String>literal("c")
                .fork(forge.getRoot(), context -> List.of(context.getSource(), context.getSource() + "!")));

        CommandDispatcher<Integer> fabric = new CommandDispatcher<>();
        ClientCommands.copy(forge, fabric, i -> i == 0 ? "deny" : i < 0 ? "src" + -i + "!" : "src" + i, s -> s.startsWith("src")
                ? (s.endsWith("!") ? -Integer.parseInt(s.substring(3, s.length() - 1)) : Integer.parseInt(s.substring(3))) : null);

        assertEquals(1, fabric.execute("a 5", 3));
        assertEquals(List.of("src3:5"), seen);
        assertEquals(1, fabric.execute("b 7", 4), "a redirect");
        assertEquals("src4:7", seen.get(1));
        assertThrows(CommandSyntaxException.class, () -> fabric.execute("a 5", 0), "the requirement sees the converted source");
        assertEquals(2, fabric.execute("c a 9", 2), "a fork: the redirect modifier's sources are converted back");
        assertEquals(Set.of("src2:9", "src2!:9"), Set.copyOf(seen.subList(2, 4)));
        var suggestions = fabric.getCompletionSuggestions(fabric.parse("a ", 6)).join();
        assertEquals(List.of("src6"), suggestions.getList().stream().map(s -> s.getText()).toList(), "suggestions get the converted source");
    }
}

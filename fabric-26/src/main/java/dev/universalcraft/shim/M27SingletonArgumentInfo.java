package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * mantle27 (26.4): the old SingletonArgumentInfo (class rule in mantle27-26.rules): an argument without settings, so
 * nothing is written for it; the receiving side makes it again from the context.
 */
public final class M27SingletonArgumentInfo<A extends ArgumentType<?>> implements M27ArgumentTypeInfo<A, M27SingletonArgumentInfo<A>.Template> {
    private final Template template;

    private M27SingletonArgumentInfo(Function<CommandBuildContext, A> constructor) {
        this.template = new Template(constructor);
    }

    public static <T extends ArgumentType<?>> M27SingletonArgumentInfo<T> contextFree(Supplier<T> constructor) {
        return new M27SingletonArgumentInfo<>(context -> constructor.get());
    }

    public static <T extends ArgumentType<?>> M27SingletonArgumentInfo<T> contextAware(Function<CommandBuildContext, T> constructor) {
        return new M27SingletonArgumentInfo<>(constructor);
    }

    @Override
    public void serializeToNetwork(Template template, FriendlyByteBuf buf) { }

    @Override
    public void serializeToJson(Template template, JsonObject json) { }

    @Override
    public Template deserializeFromNetwork(FriendlyByteBuf buf) {
        return template;
    }

    @Override
    public Template unpack(A argument) {
        return template;
    }

    public final class Template implements M27ArgumentTypeInfo.Template<A> {
        private final Function<CommandBuildContext, A> constructor;

        public Template(Function<CommandBuildContext, A> constructor) {
            this.constructor = constructor;
        }

        @Override
        public A instantiate(CommandBuildContext context) {
            return constructor.apply(context);
        }

        @Override
        public M27ArgumentTypeInfo<A, ?> type() {
            return M27SingletonArgumentInfo.this;
        }
    }
}

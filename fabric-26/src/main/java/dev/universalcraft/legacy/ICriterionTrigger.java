package dev.universalcraft.legacy;

import net.minecraft.resources.Identifier;
import net.minecraft.server.PlayerAdvancements;

/** Advancement triggers of a mod's own are taken and never fire (1.12.2 advancements are not loaded yet). */
public interface ICriterionTrigger<T extends ICriterionInstance> {
    Identifier func_192163_a();

    default void func_192165_a(PlayerAdvancements advancements, Listener<T> listener) { }

    default void func_192164_b(PlayerAdvancements advancements, Listener<T> listener) { }

    default void func_192167_a(PlayerAdvancements advancements) { }

    class Listener<T extends ICriterionInstance> {
        private final T instance;

        public Listener() {
            this(null);
        }

        public Listener(T instance) {
            this.instance = instance;
        }

        public T func_192158_a() {
            return instance;
        }

        public void func_192159_a(PlayerAdvancements advancements) {
        }
    }
}

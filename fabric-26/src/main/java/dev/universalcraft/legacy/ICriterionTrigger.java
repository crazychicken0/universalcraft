package dev.universalcraft.legacy;

import net.minecraft.resources.Identifier;

/** Advancement triggers of a mod's own are taken and never fire. */
public interface ICriterionTrigger<T> {
    Identifier func_192163_a();

    class Listener<T> {
        public T func_192158_a() {
            return null;
        }

        public void func_192159_a(net.minecraft.server.PlayerAdvancements advancements) {
        }
    }
}

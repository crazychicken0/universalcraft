package dev.universalcraft.legacy;

import net.minecraft.resources.Identifier;

public class AbstractCriterionInstance implements ICriterionInstance {
    private final Identifier id;

    public AbstractCriterionInstance(Identifier id) {
        this.id = id;
    }

    @Override
    public Identifier func_192244_a() {
        return id;
    }
}

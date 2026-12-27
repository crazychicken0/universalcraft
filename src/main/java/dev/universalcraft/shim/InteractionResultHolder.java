package dev.universalcraft.shim;

import net.minecraft.world.InteractionResult;

/** Stands in for the class of this name, removed in 1.21.2. The members have the names mods refer to them by. */
public class InteractionResultHolder<T> {
    private final InteractionResult field_5815;
    private final T field_5816;

    public InteractionResultHolder(InteractionResult result, T object) {
        this.field_5815 = result;
        this.field_5816 = object;
    }

    /** getResult */
    public InteractionResult method_5467() { return field_5815; }
    /** getObject */
    public T method_5466() { return field_5816; }
    /** success */
    public static <T> InteractionResultHolder<T> method_22427(T object) { return new InteractionResultHolder<>(InteractionResult.SUCCESS, object); }
    /** consume */
    public static <T> InteractionResultHolder<T> method_22428(T object) { return new InteractionResultHolder<>(InteractionResult.CONSUME, object); }
    /** pass */
    public static <T> InteractionResultHolder<T> method_22430(T object) { return new InteractionResultHolder<>(InteractionResult.PASS, object); }
    /** fail */
    public static <T> InteractionResultHolder<T> method_22431(T object) { return new InteractionResultHolder<>(InteractionResult.FAIL, object); }
    /** sidedSuccess */
    public static <T> InteractionResultHolder<T> method_29237(T object, boolean client) {
        return client ? method_22427(object) : method_22428(object);
    }
}
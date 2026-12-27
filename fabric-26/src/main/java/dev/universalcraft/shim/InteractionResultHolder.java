package dev.universalcraft.shim;

import net.minecraft.world.InteractionResult;

/**
 * The copy for 26.4. Mods converted to 26.4 refer to members by Mojang's names, UniversalCraft's own code ported from
 * 1.21.10 by the intermediary ones, so it has both. See the 1.21.10 copy.
 */
public class InteractionResultHolder<T> {
    private final InteractionResult field_5815;
    private final T field_5816;

    public InteractionResultHolder(InteractionResult result, T object) {
        this.field_5815 = result;
        this.field_5816 = object;
    }

    public InteractionResult method_5467() { return field_5815; }
    public T method_5466() { return field_5816; }
    public static <T> InteractionResultHolder<T> method_22427(T object) { return new InteractionResultHolder<>(InteractionResult.SUCCESS, object); }
    public static <T> InteractionResultHolder<T> method_22428(T object) { return new InteractionResultHolder<>(InteractionResult.CONSUME, object); }
    public static <T> InteractionResultHolder<T> method_22430(T object) { return new InteractionResultHolder<>(InteractionResult.PASS, object); }
    public static <T> InteractionResultHolder<T> method_22431(T object) { return new InteractionResultHolder<>(InteractionResult.FAIL, object); }
    public static <T> InteractionResultHolder<T> method_29237(T object, boolean client) {
        return client ? method_22427(object) : method_22428(object);
    }

    // ---- Mojang's names ----
    public InteractionResult getResult() { return method_5467(); }
    public T getObject() { return method_5466(); }
    public static <T> InteractionResultHolder<T> success(T object) { return method_22427(object); }
    public static <T> InteractionResultHolder<T> consume(T object) { return method_22428(object); }
    public static <T> InteractionResultHolder<T> pass(T object) { return method_22430(object); }
    public static <T> InteractionResultHolder<T> fail(T object) { return method_22431(object); }
    public static <T> InteractionResultHolder<T> sidedSuccess(T object, boolean client) { return method_29237(object, client); }
}

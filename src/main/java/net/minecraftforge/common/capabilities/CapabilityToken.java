package net.minecraftforge.common.capabilities;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/** Made as an anonymous subclass, {@code new CapabilityToken<IFoo>(){}}, so that its type argument can be read. */
public abstract class CapabilityToken<T> {
    public CapabilityToken() { }

    protected final String getType() {
        Type t = getClass().getGenericSuperclass();
        if (!(t instanceof ParameterizedType p)) throw new IllegalStateException("CapabilityToken must be subclassed with a type argument: " + getClass());
        return CapabilityManager.typeName(p.getActualTypeArguments()[0]);
    }

    @Override
    public String toString() {
        return "CapabilityToken[" + getType() + "]";
    }
}

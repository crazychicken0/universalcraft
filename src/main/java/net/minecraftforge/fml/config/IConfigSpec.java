package net.minecraftforge.fml.config;

public interface IConfigSpec<T extends IConfigSpec<T>> {
    @SuppressWarnings("unchecked")
    default T self() {
        return (T) this;
    }
}

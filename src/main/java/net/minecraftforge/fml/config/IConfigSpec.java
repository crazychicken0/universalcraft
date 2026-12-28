package net.minecraftforge.fml.config;

public interface IConfigSpec<T extends IConfigSpec<T>> {
    @SuppressWarnings("unchecked")
    default T self() {
        return (T) this;
    }

    /** Takes these values as the loaded ones, without a file of their own: what a server sends a client. */
    default void acceptConfig(com.electronwill.nightconfig.core.CommentedConfig config) {
        throw new UnsupportedOperationException("This config cannot take values from elsewhere");
    }
}

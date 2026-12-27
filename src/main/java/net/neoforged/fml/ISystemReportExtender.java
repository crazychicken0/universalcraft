package net.neoforged.fml;

import java.util.function.Supplier;

public interface ISystemReportExtender extends Supplier<String> {
    String getLabel();

    default boolean isActive() {
        return true;
    }
}

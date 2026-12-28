package net.minecraftforge.fml.config;

import net.minecraftforge.fml.event.config.ModConfigEvent;

/** A config event, as libraries that load configs themselves make and hand out. */
public interface IConfigEvent {
    ModConfig getConfig();

    static IConfigEvent loading(ModConfig config) {
        return new ModConfigEvent.Loading(config);
    }

    static IConfigEvent reloading(ModConfig config) {
        return new ModConfigEvent.Reloading(config);
    }

    static IConfigEvent unloading(ModConfig config) {
        return new ModConfigEvent.Unloading(config);
    }
}
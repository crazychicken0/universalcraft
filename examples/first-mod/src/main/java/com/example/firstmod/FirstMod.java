package com.example.firstmod;

import dev.universalcraft.api.UBlockBreakEvent;
import dev.universalcraft.api.UBlockSettings;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.UItemSettings;
import dev.universalcraft.api.UMod;
import dev.universalcraft.api.UModContext;
import dev.universalcraft.api.USound;

/** A ruby, and a glowing lamp that drops one when you right-click it. */
public final class FirstMod implements UMod {
    @Override
    public void start(UModContext mod) {
        String ruby = mod.registerItem("ruby", new UItemSettings().maxStack(16));

        String lamp = mod.registerBlock("ruby_lamp", new UBlockSettings()
                .strength(0.6f)
                .light(12)
                .sound(USound.GLASS)
                .onUse((level, pos, player) -> {
                    level.dropItem(pos.plus(0, 1, 0), ruby, 1);
                    player.sendMessage("Hello " + player.name() + ", here is a ruby from the lamp at "
                            + pos.x() + " " + pos.y() + " " + pos.z() + ".");
                }));

        // Called on the server whenever a player is about to break any block.
        UEvents.listen(UBlockBreakEvent.class, event -> {
            if (!event.state().isBlock(lamp) || event.cancelled()) return;
            event.player().sendMessage("The lamp goes out.");
            mod.log().info(event.player().name() + " broke a ruby lamp");
        });

        mod.log().info("First Mod is ready: " + ruby + " and " + lamp);
    }
}
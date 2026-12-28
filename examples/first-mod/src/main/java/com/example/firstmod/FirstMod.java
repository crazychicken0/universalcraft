package com.example.firstmod;

import dev.universalcraft.api.UBlockBreakEvent;
import dev.universalcraft.api.UBlockSettings;
import dev.universalcraft.api.UItemSettings;
import dev.universalcraft.api.UMod;
import dev.universalcraft.api.UModContext;
import dev.universalcraft.api.USound;

/** A ruby that turns stone into a glowing lamp, and the lamp, which drops a ruby when you right-click it. */
public final class FirstMod implements UMod {
    @Override
    public void start(UModContext mod) {
        String ruby = mod.registerItem("ruby", new UItemSettings()
                .maxStack(16)
                .onUse(use -> {
                    // pos() is null for a click in the air.
                    if (use.pos() == null) {
                        use.player().sendMessage("The ruby glints. Right-click stone with it to make a lamp.");
                    } else if (use.level().block(use.pos()).isBlock("stone")) {
                        use.level().setBlock(use.pos(), mod.id() + ":ruby_lamp");
                        use.shrink(1); // not in creative
                    }
                }));

        String lamp = mod.registerBlock("ruby_lamp", new UBlockSettings()
                .strength(0.6f)
                .light(12)
                .sound(USound.GLASS)
                .onUse(use -> {
                    use.level().dropItem(use.pos().plus(0, 1, 0), ruby, 1);
                    use.player().sendMessage("Hello " + use.player().name() + ", here is a ruby from the lamp at "
                            + use.pos().x() + " " + use.pos().y() + " " + use.pos().z() + ".");
                }));

        // Called on the server whenever a player is about to break any block.
        mod.listen(UBlockBreakEvent.class, event -> {
            if (!event.state().isBlock(lamp) || event.cancelled()) return;
            event.player().sendMessage("The lamp goes out.");
            mod.log().info(event.player().name() + " broke a ruby lamp");
        });

        mod.log().info("First Mod is ready: " + ruby + " and " + lamp);
    }
}
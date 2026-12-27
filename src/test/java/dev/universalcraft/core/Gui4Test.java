package dev.universalcraft.core;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The overrides the old game never called on a mod's class (Uncalled, uncalled.txt). */
class Gui4Test {
    private static final String SCREEN = "net/minecraft/client/gui/screens/Screen", CLICKED = "handleComponentClicked(Lnet/minecraft/network/chat/Style;)Z";

    @Test
    void aConfigScreenWasNeverAskedByTheGame() {
        List<String> ancestors = List.of("me/shedaniel/clothconfig2/gui/AbstractConfigScreen", SCREEN, "java/lang/Object");
        assertTrue(Uncalled.onlyByTheMod(SCREEN, CLICKED, ancestors));
        // the same under intermediary names
        assertTrue(Uncalled.onlyByTheMod("net/minecraft/class_437", "method_25430(Lnet/minecraft/class_2583;)Z",
                List.of("mod/Screen", "net/minecraft/class_437", "java/lang/Object")));
    }

    @Test
    void screensTheGameAskedKeepTheBlocker() {
        assertFalse(Uncalled.onlyByTheMod(SCREEN, CLICKED, List.of("mod/MyChat", "net/minecraft/client/gui/screens/ChatScreen", SCREEN)));
        assertFalse(Uncalled.onlyByTheMod(SCREEN, CLICKED, List.of("mod/MyBook", "net/minecraft/client/gui/screens/inventory/BookViewScreen", SCREEN)));
        assertFalse(Uncalled.onlyByTheMod("net/minecraft/class_437", "method_25430(Lnet/minecraft/class_2583;)Z",
                List.of("mod/Death", "net/minecraft/class_418", "net/minecraft/class_437")));
    }

    @Test
    void otherMethodsAndUnknownAncestryKeepTheBlocker() {
        assertFalse(Uncalled.onlyByTheMod(SCREEN, "mouseClicked(DDI)Z", List.of("mod/S", SCREEN)));
        assertFalse(Uncalled.onlyByTheMod(SCREEN, CLICKED, null));
    }
}

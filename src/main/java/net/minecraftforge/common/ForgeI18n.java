package net.minecraftforge.common;

import net.minecraft.locale.Language;

/**
 * tinkers13: Forge's access to the raw translation patterns. Forge kept a copy of the strings of the language the game
 * had loaded (ClientLanguage on a client, the default language on a server) and answered from it; the game's current
 * Language holds the same strings. Only getPattern is here: parseMessage and parseFormat use Forge's own message
 * format extensions and stay reported where used.
 */
public final class ForgeI18n {
    private ForgeI18n() { }

    /** The raw pattern for the key, or the key itself if the language has none. */
    public static String getPattern(String patternName) {
        return Language.getInstance().getOrDefault(patternName, patternName);
    }
}

package dev.universalcraft.api;

/**
 * What a frontend needs from the running game; each backend implements it.
 *
 * <p>For UniversalCraft's own use: it can change between versions. Mods use the handles' methods instead.
 */
public interface UHost {
    /** The mobGriefing rule; false on a client. */
    boolean mobGriefingRule(ULevel level);

    /**
     * Fires the block break event for a player as the game would, keeping the client in step. {@code refused} is
     * whether the held item or the game mode already forbids it.
     */
    UBlockBreakEvent breakBlock(ULevel level, UPos pos, UPlayer player, boolean refused);

    /** See {@link UPos#of}. */
    UPos posOf(int x, int y, int z);

    /** See {@link UPos#x}. */
    int posX(UPos pos);

    /** See {@link UPos#y}. */
    int posY(UPos pos);

    /** See {@link UPos#z}. */
    int posZ(UPos pos);

    /** See {@link UPos#plus}. */
    UPos posPlus(UPos pos, int dx, int dy, int dz);

    /** See {@link UBlockState#blockId}. */
    String blockId(UBlockState state);

    /** See {@link ULevel#isClient}. */
    boolean isClient(ULevel level);

    /** See {@link ULevel#block}. */
    UBlockState block(ULevel level, UPos pos);

    /** See {@link ULevel#setBlock(UPos, String)}. */
    boolean setBlock(ULevel level, UPos pos, String blockId);

    /** See {@link ULevel#setBlock(UPos, UBlockState)}. */
    boolean setBlock(ULevel level, UPos pos, UBlockState state);

    /** See {@link ULevel#dropItem}. */
    boolean dropItem(ULevel level, UPos pos, String itemId, int count);

    /** See {@link UPlayer#name}. */
    String playerName(UPlayer player);

    /** See {@link UPlayer#sendMessage}. */
    void sendMessage(UPlayer player, String text);
}
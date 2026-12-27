package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.WritableLevelData;

/**
 * The 26.4 copy of C32LevelData (see the 1.21.10 one), with the old methods under the names the 26.4 translation gives
 * them. 26.4 level data also lost day time and weather: C32Level reads getDayTime() for its clocks and isRaining() /
 * isThundering() when it is made; setRaining is kept as the old abstract method (the game sets weather on the server's
 * weather data now, never on a mod's level data).
 */
public interface C32LevelData extends WritableLevelData {
    void setXSpawn(int x);

    void setYSpawn(int y);

    void setZSpawn(int z);

    void setSpawnAngle(float angle);

    int getXSpawn();

    int getYSpawn();

    int getZSpawn();

    float getSpawnAngle();

    long getDayTime();

    boolean isThundering();

    boolean isRaining();

    void setRaining(boolean raining);

    GameRules getGameRules();

    @Override
    default LevelData.RespawnData getRespawnData() {
        return LevelData.RespawnData.of(Level.OVERWORLD, new BlockPos(getXSpawn(), getYSpawn(), getZSpawn()), getSpawnAngle(), 0.0F);
    }

    @Override
    default void setSpawn(LevelData.RespawnData data) {
        BlockPos pos = data.pos();
        setXSpawn(pos.getX());
        setYSpawn(pos.getY());
        setZSpawn(pos.getZ());
        setSpawnAngle(data.yaw());
    }
}

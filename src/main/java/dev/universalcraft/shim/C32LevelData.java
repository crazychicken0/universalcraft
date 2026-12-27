package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.WritableLevelData;

/**
 * What a 1.20.1 mod's own WritableLevelData lists instead ("&lt;1.20.2 implement" in client32.rules), such as Mantle's
 * FakeLevelData. 1.20.1 kept the spawn as x, y, z and angle; 1.21.9 made it one RespawnData (dimension, position, yaw,
 * pitch). getRespawnData() builds it from the old getters in the overworld (1.20.1's level data had no dimension and
 * the overworld is where the old spawn was) with pitch 0, which 1.20.1 had none of; setSpawn(data) hands position and
 * yaw to the old setters. The old methods are declared under their 1.20.1 intermediary names (fabric-26 has its own
 * copy with the 26.4 names). getGameRules() is kept as the old abstract method: the game no longer asks level data
 * for game rules (only the server has them), so nothing called it on a mod's level data except the mod itself.
 */
public interface C32LevelData extends WritableLevelData {
    /** setXSpawn */
    void method_27416(int x);

    /** setYSpawn */
    void method_27417(int y);

    /** setZSpawn */
    void method_27419(int z);

    /** setSpawnAngle */
    void method_30657(float angle);

    /** getXSpawn */
    int method_215();

    /** getYSpawn */
    int method_144();

    /** getZSpawn */
    int method_166();

    /** getSpawnAngle */
    float method_30656();

    /** getGameRules */
    GameRules method_146();

    @Override
    default LevelData.RespawnData getRespawnData() {
        return LevelData.RespawnData.of(Level.OVERWORLD, new BlockPos(method_215(), method_144(), method_166()), method_30656(), 0.0F);
    }

    @Override
    default void setSpawn(LevelData.RespawnData data) {
        BlockPos pos = data.pos();
        method_27416(pos.getX());
        method_27417(pos.getY());
        method_27419(pos.getZ());
        method_30657(data.yaw());
    }
}

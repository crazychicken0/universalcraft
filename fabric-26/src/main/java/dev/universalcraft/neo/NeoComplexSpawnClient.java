package dev.universalcraft.neo;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.entity.Entity;

/** Client receiver for {@link NeoComplexSpawn}. */
final class NeoComplexSpawnClient {
    private static volatile boolean registered;

    private NeoComplexSpawnClient() { }

    static synchronized void register() {
        if (registered) return;
        registered = true;
        ClientPlayNetworking.registerGlobalReceiver(NeoComplexSpawn.TYPE, (payload, ctx) -> {
            if (ctx.client().level == null) return;
            Entity entity = ctx.client().level.getEntity(payload.entityId());
            if (entity != null) {
                NeoComplexSpawn.read(entity, payload.data());
            }
        });
    }
}

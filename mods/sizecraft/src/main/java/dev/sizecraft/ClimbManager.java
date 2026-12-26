package dev.sizecraft;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClimbManager {
    private static final Map<UUID, Long> ACTIVE_UNTIL = new ConcurrentHashMap<>();
    private ClimbManager() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SizeCraft.CLIMB_PACKET, (server, player, handler, buf, sender) -> {
            boolean active = buf.readBoolean();
            server.execute(() -> {
                if (active) ACTIVE_UNTIL.put(player.getUUID(), System.currentTimeMillis() + 500L);
                else ACTIVE_UNTIL.remove(player.getUUID());
            });
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long now = System.currentTimeMillis();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                float scale = SizeCraft.getScale(player);
                if (scale >= 1.0F) continue;
                boolean manual = ACTIVE_UNTIL.getOrDefault(player.getUUID(), 0L) > now;
                boolean auto = player instanceof ScaleAccess access && access.sizecraft$isAutoClimbEnabled() && player.horizontalCollision;
                if (!manual && !auto) continue;
                Vec3 motion = player.getDeltaMovement();
                dev.sizecraft.config.ConfigManager.Values cfg = dev.sizecraft.config.ConfigManager.get();
                float climb = Math.min(cfg.climbMax, Math.max(cfg.climbMin, scale * cfg.climbFactor));
                player.setDeltaMovement(motion.x * 0.35, climb, motion.z * 0.35);
                player.fallDistance = 0.0F;
            }
        });
    }
}

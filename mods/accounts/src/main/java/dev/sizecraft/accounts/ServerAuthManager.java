package dev.sizecraft.accounts;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import java.util.Map;
import java.util.UUID;
public final class ServerAuthManager {
    public static final ResourceLocation AUTH_CHANNEL = new ResourceLocation("sizecraft_accounts", "auth"); private static final AccountStore STORE = AccountStore.get();
    private ServerAuthManager() {}
    public static void initialize() {
        ServerPlayNetworking.registerGlobalReceiver(AUTH_CHANNEL, (server, player, handler, buf, responseSender) -> { String nickname = buf.readUtf(16), sessionId = buf.readUtf(128), proof = buf.readUtf(256); if (!player.getGameProfile().getName().equals(nickname)) { player.connection.disconnect(Component.literal("Ник в игре не совпадает с ником в лаунчере")); return; } if (STORE.verifyJoin(sessionId, nickname, proof)) { AuthState.authenticate(player); player.sendSystemMessage(Component.literal("SizeCraft: аккаунт подтверждён. Хорошей игры!"), false); } else player.connection.disconnect(Component.literal("Сессия недействительна. Войди заново в SizeCraft Launcher")); });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> { if (!AccountsConfig.get().requireAuth) return; AuthState.pending(handler.player); handler.player.sendSystemMessage(Component.literal("SizeCraft: подтверждаем аккаунт…"), false); });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> AuthState.remove(handler.player));
        ServerTickEvents.END_SERVER_TICK.register(ServerAuthManager::tick);
    }
    private static void tick(MinecraftServer server) { long now = System.currentTimeMillis(); for (Map.Entry<UUID, AuthState.Pending> entry : AuthState.pendingPlayers().entrySet()) { ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey()); if (player == null) continue; AuthState.Pending pending = entry.getValue(); if (now >= pending.deadline) { player.connection.disconnect(Component.literal("Не удалось подтвердить аккаунт за 20 секунд. Запусти игру через SizeCraft Launcher")); continue; } player.connection.teleport(pending.x, pending.y, pending.z, player.getYRot(), player.getXRot()); player.setDeltaMovement(Vec3.ZERO); player.fallDistance = 0.0F; player.invulnerableTime = 20; } }
}

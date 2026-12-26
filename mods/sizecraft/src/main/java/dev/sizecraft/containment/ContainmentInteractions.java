package dev.sizecraft.containment;
import dev.sizecraft.PlayerInteractions;
import dev.sizecraft.SizeCraft;
import dev.sizecraft.item.FilledJarItem;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
public final class ContainmentInteractions {
    public enum Type { JAR, ROPE, POCKET }
    private record State(Type type, ServerPlayer holder, ServerPlayer target, Vec3 anchor, boolean invisible, boolean invulnerable, long releaseAt) {}
    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();
    private ContainmentInteractions() {}
    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SizeCraft.POCKET_PACKET, (server, player, handler, buf, sender) -> server.execute(() -> pocketAction(player)));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (State state : STATES.values()) {
                ServerPlayer holder = state.holder(), target = state.target();
                if (!holder.isAlive() || !target.isAlive() || System.currentTimeMillis() >= state.releaseAt()) { release(target); continue; }
                if (state.type() == Type.ROPE) { if (target.position().distanceToSqr(state.anchor()) > 0.0025) target.connection.teleport(state.anchor().x, state.anchor().y, state.anchor().z, target.getYRot(), target.getXRot()); Vec3 motion = target.getDeltaMovement(); target.setDeltaMovement(0, Math.min(0, motion.y), 0); target.fallDistance = 0; }
                else { if (target.getVehicle() != holder) target.startRiding(holder, true); if (state.type() == Type.JAR && server.getTickCount() % 20 == 0 && !FilledJarItem.containsFor(holder, target.getUUID())) release(target); }
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> { ServerPlayer player = handler.player; release(player); for (State state : STATES.values()) if (state.holder() == player) release(state.target()); });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> { release(oldPlayer); newPlayer.setInvisible(false); });
    }
    public static boolean jar(ServerPlayer holder, ServerPlayer target) { if (!pair(holder, target) || STATES.containsKey(target.getUUID())) return false; capture(new State(Type.JAR, holder, target, target.position(), target.isInvisible(), target.isInvulnerable(), System.currentTimeMillis() + 300_000L)); return true; }
    public static boolean rope(ServerPlayer holder, ServerPlayer target) {
        if (STATES.values().stream().anyMatch(s -> s.type() == Type.ROPE && s.holder() == holder && s.target() == target)) { release(target); return true; }
        if (holder == target || !dev.sizecraft.ConsentManager.can(holder, target, dev.sizecraft.ConsentManager.ROPE) || STATES.containsKey(target.getUUID())) return false;
        capture(new State(Type.ROPE, holder, target, target.position(), target.isInvisible(), target.isInvulnerable(), System.currentTimeMillis() + 60_000L)); return true;
    }
    private static void pocketAction(ServerPlayer player) {
        if (STATES.containsKey(player.getUUID())) { release(player); return; }
        for (State state : STATES.values()) if (state.holder() == player) { release(state.target()); return; }
        ServerPlayer giant = nearest(player);
        if (giant == null || SizeCraft.getScale(player) / SizeCraft.getScale(giant) > 0.25F || !PlayerInteractions.canInteract(player, giant) || !dev.sizecraft.ConsentManager.can(player, giant, dev.sizecraft.ConsentManager.POCKET)) { player.displayClientMessage(Component.literal("Подойди к большому игроку; ему нужно включить /size capture"), true); return; }
        capture(new State(Type.POCKET, giant, player, player.position(), player.isInvisible(), player.isInvulnerable(), System.currentTimeMillis() + 300_000L));
        player.displayClientMessage(Component.literal("Ты в кармане. V или /size escape — выбраться"), true); giant.displayClientMessage(Component.literal(player.getGameProfile().getName() + " забрался тебе в карман"), true);
    }
    public static boolean canCapture(ServerPlayer holder, ServerPlayer target) { return pair(holder, target); }
    private static boolean pair(ServerPlayer holder, ServerPlayer target) { return SizeCraft.getScale(holder) / SizeCraft.getScale(target) >= 4.0F && PlayerInteractions.canInteract(holder, target) && dev.sizecraft.ConsentManager.can(holder, target, dev.sizecraft.ConsentManager.JAR); }
    private static void capture(State state) { ServerPlayer target = state.target(); STATES.put(target.getUUID(), state); target.setInvisible(state.type() != Type.ROPE); target.setInvulnerable(state.type() != Type.ROPE); if (state.type() != Type.ROPE) target.startRiding(state.holder(), true); target.displayClientMessage(Component.literal(switch (state.type()) { case JAR -> "Тебя поместили в банку. /size escape — выбраться"; case ROPE -> "Тебя связали на 60 секунд. /size escape — освободиться"; case POCKET -> "Ты в кармане"; }), true); }
    public static boolean escape(ServerPlayer player) { return STATES.containsKey(player.getUUID()) && release(player); }
    public static boolean handleR(ServerPlayer player) { if (STATES.containsKey(player.getUUID())) return release(player); for (State state : STATES.values()) if (state.holder() == player) return release(state.target()); return false; }
    public static boolean release(ServerPlayer player) { return release(player, true); }
    public static boolean release(ServerPlayer player, boolean consumeJar) { State state = STATES.remove(player.getUUID()); if (state == null) return false; player.stopRiding(); player.setInvisible(state.invisible()); player.setInvulnerable(state.invulnerable()); player.setDeltaMovement(Vec3.ZERO); if (consumeJar && state.type() == Type.JAR) dev.sizecraft.item.FilledJarItem.consumeFor(state.holder(), player.getUUID()); player.displayClientMessage(Component.literal("Ты свободен"), true); state.holder().displayClientMessage(Component.literal(player.getGameProfile().getName() + " освобождён"), true); return true; }
    private static ServerPlayer nearest(ServerPlayer player) { ServerPlayer best = null; double bestDistance = 16.0; Vec3 look = player.getLookAngle(); for (ServerPlayer candidate : player.getServer().getPlayerList().getPlayers()) { if (candidate == player || candidate.level() != player.level()) continue; Vec3 offset = candidate.position().subtract(player.position()); double distance = offset.lengthSqr(); if (distance > bestDistance || distance < 0.01 || look.dot(offset.normalize()) < 0.65) continue; best = candidate; bestDistance = distance; } return best; }
}

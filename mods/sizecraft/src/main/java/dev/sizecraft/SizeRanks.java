package dev.sizecraft;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class SizeRanks {
    private static final int[] COOLDOWNS = {90, 40, 15, 5};
    private static final int[] PRESETS = {1, 3, 5, 8};
    private static final String[] NAMES = {"Обычный", "Аномал", "Двуликий", "Абсолют"};
    private static final Map<UUID, Set<UUID>> CONSENTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> COMBAT_IMMUNITY = new ConcurrentHashMap<>();
    private static final Map<UUID, Restore> RESTORES = new ConcurrentHashMap<>();
    private record Restore(float scale, long restoreAt) {}
    private SizeRanks() {}
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long now = System.currentTimeMillis();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                Restore restore = RESTORES.get(player.getUUID());
                if (restore != null && now >= restore.restoreAt() && canFit(player, restore.scale())) { SizeCraft.setScale(player, restore.scale()); SizeCraft.syncAll(server, player); RESTORES.remove(player.getUUID()); player.displayClientMessage(Component.literal("Прежний размер восстановлен"), true); }
            }
        });
    }
    public static int rank(ServerPlayer player) { return player instanceof ScaleAccess access ? access.sizecraft$getRank() : 0; }
    public static String rankName(ServerPlayer player) { return NAMES[rank(player)]; }
    public static boolean self(ServerPlayer player, float scale, boolean reset) {
        ScaleAccess access = (ScaleAccess) player;
        if (!reset && !player.hasPermissions(2)) { long remaining = access.sizecraft$getNextChangeAt() - System.currentTimeMillis(); if (remaining > 0) { player.displayClientMessage(Component.literal("Переключение через " + ((remaining + 999) / 1000) + " сек."), true); return false; } }
        if (!canFit(player, scale)) { player.displayClientMessage(Component.literal("Здесь недостаточно места для такого размера"), true); return false; }
        float applied = SizeCraft.setScale(player, scale);
        if (!reset && !player.hasPermissions(2)) access.sizecraft$setNextChangeAt(System.currentTimeMillis() + COOLDOWNS[rank(player)] * 1000L);
        SizeCraft.syncAll(player.getServer(), player); player.displayClientMessage(Component.literal("Размер: " + applied + "x"), true); return true;
    }
    public static boolean canManipulate(ServerPlayer actor, ServerPlayer target, boolean combat) {
        if (!combat && SessionManager.inSession(actor, target, ConsentManager.SIZE_CHANGE)) return true;
        if (rank(actor) < 1 || !PlayerInteractions.enabled(target)) return false;
        if (combat) { long immuneUntil = COMBAT_IMMUNITY.getOrDefault(target.getUUID(), 0L); return rank(actor) >= 2 && pvp(actor) && pvp(target) && System.currentTimeMillis() >= immuneUntil; }
        return CONSENTS.getOrDefault(target.getUUID(), Set.of()).contains(actor.getUUID());
    }
    public static boolean other(ServerPlayer actor, ServerPlayer target, float scale, boolean combat) {
        if (!combat && !ConsentManager.can(actor, target, ConsentManager.SIZE_CHANGE)) { ConsentManager.messageMissing(actor, ConsentManager.SIZE_CHANGE); return false; }
        if (!canManipulate(actor, target, combat)) { actor.displayClientMessage(Component.literal(combat ? "Нужен уровень 99 ₽, PvP у обоих и отсутствие иммунитета" : "Нужен донат и разрешение игрока: /size allow " + actor.getGameProfile().getName()), true); return false; }
        if (!canFit(target, scale)) { actor.displayClientMessage(Component.literal("Рядом с игроком недостаточно места"), true); return false; }
        RESTORES.putIfAbsent(target.getUUID(), new Restore(SizeCraft.getScale(target), System.currentTimeMillis() + 30_000L)); SizeCraft.setScale(target, scale); SizeCraft.syncAll(actor.getServer(), target);
        if (combat) COMBAT_IMMUNITY.put(target.getUUID(), System.currentTimeMillis() + 60_000L);
        actor.displayClientMessage(Component.literal("Размер " + target.getGameProfile().getName() + " временно изменён"), true);
        target.displayClientMessage(Component.literal(actor.getGameProfile().getName() + " временно изменил твой размер. /size reset — сброс"), true); return true;
    }
    public static void allow(ServerPlayer owner, ServerPlayer manipulator) { CONSENTS.computeIfAbsent(owner.getUUID(), id -> ConcurrentHashMap.newKeySet()).add(manipulator.getUUID()); }
    public static void deny(ServerPlayer owner, ServerPlayer manipulator) { Set<UUID> allowed = CONSENTS.get(owner.getUUID()); if (allowed != null) allowed.remove(manipulator.getUUID()); }
    public static boolean group(ServerPlayer actor, float scale) {
        if (rank(actor) < 3) return false; int count = 0;
        for (ServerPlayer target : actor.getServer().getPlayerList().getPlayers()) if (target != actor && target.distanceTo(actor) <= 8.0F && canManipulate(actor, target, false) && canFit(target, scale)) { other(actor, target, scale, false); count++; }
        actor.displayClientMessage(Component.literal("Изменено игроков: " + count), true); return true;
    }
    public static boolean swap(ServerPlayer actor, ServerPlayer target) {
        if (rank(actor) < 3 || !canManipulate(actor, target, false)) return false;
        float actorScale = SizeCraft.getScale(actor), targetScale = SizeCraft.getScale(target);
        if (!canFit(actor, targetScale) || !canFit(target, actorScale)) return false;
        RESTORES.putIfAbsent(target.getUUID(), new Restore(targetScale, System.currentTimeMillis() + 30_000L)); SizeCraft.setScale(actor, targetScale); SizeCraft.setScale(target, actorScale); SizeCraft.syncAll(actor.getServer(), actor); SizeCraft.syncAll(actor.getServer(), target); return true;
    }
    public static boolean savePreset(ServerPlayer player, String name) { ScaleAccess access = (ScaleAccess) player; CompoundTag presets = access.sizecraft$getPresets(); if (!presets.contains(name) && presets.getAllKeys().size() >= PRESETS[rank(player)]) return false; presets.putFloat(name, SizeCraft.getScale(player)); access.sizecraft$setPresets(presets); return true; }
    public static float preset(ServerPlayer player, String name) { CompoundTag presets = ((ScaleAccess) player).sizecraft$getPresets(); return presets.contains(name) ? presets.getFloat(name) : Float.NaN; }
    public static Set<String> presetNames(ServerPlayer player) { return ((ScaleAccess) player).sizecraft$getPresets().getAllKeys(); }
    public static int presetLimit(ServerPlayer player) { return PRESETS[rank(player)]; }
    public static boolean pvp(ServerPlayer player) { return ((ScaleAccess) player).sizecraft$isPvpEnabled(); }
    public static boolean canFit(ServerPlayer player, float scale) { double width = 0.6 * scale, height = 1.8 * scale; AABB box = new AABB(player.getX() - width / 2, player.getY(), player.getZ() - width / 2, player.getX() + width / 2, player.getY() + height, player.getZ() + width / 2); return player.level().noCollision(player, box); }
}

package dev.sizecraft;

import dev.sizecraft.prop.PropManager;
import dev.sizecraft.terrarium.TerrariumRooms;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.*;

public final class SessionManager {
    public static final String[] SCENARIOS = {"Свободная игра", "Прогулка с гигантом", "Гигантская комната", "Найди кроху", "Сравнение размеров"};
    private static final Map<UUID, Invite> PENDING = new HashMap<>();
    private static final Map<UUID, Session> ACTIVE = new HashMap<>();
    private record Invite(UUID from, String fromName, UUID to, int scenario, float fromScale, float toScale, int types, long duration, long created) {}
    private record MemberState(ServerLevel level, float scale, Vec3 position) {}
    private record Placed(BlockPos pos, Block block) {}
    private static class Session {
        final MinecraftServer server; final int scenario, types; final long duration, endAt;
        long nextMessage = System.currentTimeMillis() + 20_000L;
        final Map<UUID, MemberState> previous = new HashMap<>();
        final Set<UUID> members = new HashSet<>();
        final List<Placed> blocks = new ArrayList<>();
        final List<UUID> props = new ArrayList<>();
        Session(MinecraftServer server, int scenario, int types, long duration) { this.server = server; this.scenario = scenario; this.types = types; this.duration = duration; this.endAt = System.currentTimeMillis() + duration; }
    }
    private SessionManager() {}
    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SizeCraft.SESSION_PACKET, (server, player, handler, buf, sender) -> {
            byte action = buf.readByte(); String target = buf.readUtf(); byte scenario = buf.readByte(), duration = buf.readByte();
            server.execute(() -> { if (action == 0) invite(player, target, scenario, duration); else if (action == 1) accept(player); else if (action == 2) decline(player); else if (action == 3) stopFor(player, "Сессия остановлена"); else open(player); });
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long now = System.currentTimeMillis();
            for (Session session : new ArrayList<>(ACTIVE.values())) {
                if (now >= session.endAt || session.members.size() < 2) { finish(session, "Время сессии истекло"); continue; }
                for (UUID id : session.members) if (session.server.getPlayerList().getPlayer(id) == null) { finish(session, "Участник покинул сервер"); break; }
                if (now >= session.nextMessage) {
                    session.nextMessage = now + 20_000L;
                    for (UUID id : session.members) {
                        ServerPlayer player = session.server.getPlayerList().getPlayer(id); if (player == null) continue;
                        long minutes = Math.max(1, (session.endAt - now) / 60_000L);
                        player.displayClientMessage(Component.literal("Сессия: осталось примерно " + minutes + " мин. | Стоп: /size stop"), true);
                    }
                    if (session.scenario == 3) for (UUID id : session.members) {
                        ServerPlayer player = session.server.getPlayerList().getPlayer(id), other = findOther(session, player);
                        if (player != null && other != null) { double d = player.distanceTo(other); String hint = d < 10 ? "Кроха совсем близко" : d < 30 ? "Кроха в пределах 30 блоков" : "Кроха дальше 30 блоков"; player.displayClientMessage(Component.literal(hint), true); }
                    }
                }
            }
        });
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!(player instanceof ServerPlayer actor) || !(entity instanceof ServerPlayer target) || hand != InteractionHand.MAIN_HAND || !actor.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            Session session = ACTIVE.get(actor.getUUID());
            if (session != null && session.scenario == 3 && ACTIVE.get(target.getUUID()) == session && actor.distanceTo(target) < 4.0) {
                UUID inviter = session.members.stream().findFirst().get();
                if (actor.getUUID().equals(inviter)) { finish(session, "Макро нашёл кроху! Сценарий завершён"); return InteractionResult.SUCCESS; }
            }
            return InteractionResult.PASS;
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> restoreAfterJoin(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            stopFor(handler.player, "Участник отключился");
            UUID playerId = handler.player.getUUID();
            for (UUID target : new ArrayList<>(PENDING.keySet())) { Invite invite = PENDING.get(target); if (invite.from().equals(playerId) || target.equals(playerId)) PENDING.remove(target); }
        });
    }
    public static boolean allows(ServerPlayer actor, ServerPlayer target, int type) { Session session = pairSession(actor, target); return session == null || (session.types & (1 << type)) != 0; }
    public static boolean inSession(ServerPlayer actor, ServerPlayer target, int type) { Session session = pairSession(actor, target); return session != null && (session.types & (1 << type)) != 0; }
    private static Session pairSession(ServerPlayer actor, ServerPlayer target) { Session a = ACTIVE.get(actor.getUUID()), b = ACTIVE.get(target.getUUID()); return a != null && a == b ? a : null; }
    public static void trackProp(ServerPlayer owner, UUID prop) { Session session = ACTIVE.get(owner.getUUID()); if (session != null) session.props.add(prop); }
    private static void invite(ServerPlayer from, String targetName, int scenario, byte durationIndex) {
        ServerPlayer target = from.getServer().getPlayerList().getPlayerByName(targetName);
        if (target == null || target == from) { from.displayClientMessage(Component.literal("Игрок не найден или это ты сам"), true); return; }
        if (ACTIVE.containsKey(from.getUUID()) || ACTIVE.containsKey(target.getUUID())) { from.displayClientMessage(Component.literal("Один из игроков уже в сессии"), true); return; }
        if (PENDING.containsKey(target.getUUID())) { from.displayClientMessage(Component.literal("У игрока уже есть приглашение"), true); return; }
        scenario = Math.max(0, Math.min(SCENARIOS.length - 1, scenario));
        dev.sizecraft.config.ConfigManager.Values cfg = dev.sizecraft.config.ConfigManager.get();
        long duration = (durationIndex == 0 ? cfg.sessionShortMinutes : durationIndex == 1 ? cfg.sessionMediumMinutes : cfg.sessionLongMinutes) * 60_000L;
        float fromScale = SizeCraft.getScale(from), toScale = SizeCraft.getScale(target); int types;
        switch (scenario) {
            case 1 -> { fromScale = 4.0F; toScale = 0.25F; types = bits(ConsentManager.CARRY, ConsentManager.POCKET); }
            case 2 -> { fromScale = 4.0F; toScale = 0.0625F; types = bits(ConsentManager.CARRY, ConsentManager.POCKET, ConsentManager.JAR); }
            case 3 -> { fromScale = 4.0F; toScale = 0.25F; duration = cfg.sessionMediumMinutes * 60_000L; types = bits(ConsentManager.CARRY); }
            case 4 -> { fromScale = 2.0F; toScale = 0.5F; types = bits(ConsentManager.SIZE_CHANGE, ConsentManager.CARRY); }
            default -> types = 0x7F;
        }
        PENDING.put(target.getUUID(), new Invite(from.getUUID(), from.getGameProfile().getName(), target.getUUID(), scenario, fromScale, toScale, types, duration, System.currentTimeMillis()));
        from.displayClientMessage(Component.literal("Приглашение отправлено игроку " + targetName), false);
        target.displayClientMessage(Component.literal(from.getGameProfile().getName() + " зовёт в сессию «" + SCENARIOS[scenario] + "». Открой /size session"), false);
        sendStatus(target);
    }
    private static void accept(ServerPlayer target) {
        Invite invite = PENDING.remove(target.getUUID());
        if (invite == null || System.currentTimeMillis() - invite.created() > 120_000L) { target.displayClientMessage(Component.literal("Приглашения нет или оно истекло"), true); return; }
        ServerPlayer from = target.getServer().getPlayerList().getPlayer(invite.from());
        if (from == null) { target.displayClientMessage(Component.literal("Пригласивший уже не в сети"), true); return; }
        for (int i = 0; i < 7; i++) if ((invite.types() & (1 << i)) != 0 && !ConsentManager.can(from, target, i)) { target.displayClientMessage(Component.literal("Не хватает согласия: " + ConsentManager.NAMES[i] + ". Открой /size consent"), false); return; }
        Session session = new Session(from.getServer(), invite.scenario(), invite.types(), invite.duration());
        for (ServerPlayer member : List.of(from, target)) { session.members.add(member.getUUID()); session.previous.put(member.getUUID(), new MemberState((ServerLevel) member.level(), SizeCraft.getScale(member), member.position())); saveRestoreTag(member, session.previous.get(member.getUUID())); ACTIVE.put(member.getUUID(), session); }
        SizeCraft.setScale(from, invite.fromScale()); SizeCraft.setScale(target, invite.toScale()); SizeCraft.syncAll(from.getServer(), from); SizeCraft.syncAll(from.getServer(), target);
        if (session.scenario == 2) startRoom(session, from, target);
        else { target.teleportTo((ServerLevel) from.level(), from.getX() + 3, from.getY(), from.getZ(), target.getYRot(), target.getXRot()); if (session.scenario == 1 && target.getVehicle() == null) target.startRiding(from, true); }
        from.displayClientMessage(Component.literal("Сессия началась. Остановка: /size stop"), false);
        target.displayClientMessage(Component.literal("Сессия началась. Стоп в любой момент: /size stop"), false);
        sendStatus(from); sendStatus(target);
    }
    private static void startRoom(Session session, ServerPlayer from, ServerPlayer target) {
        ServerLevel world = session.server.overworld(); TerrariumRooms rooms = world.getDataStorage().computeIfAbsent(TerrariumRooms::load, TerrariumRooms::new, "sizecraft_session_rooms"); BlockPos room = rooms.allocate(); int y = 240;
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (int dy = -1; dy <= 10; dy++) { boolean shell = Math.abs(x) == 6 || Math.abs(z) == 6 || dy == -1 || dy == 10; if (!shell) continue; Block block = dy == -1 ? Blocks.STONE : SizeCraft.DOME_SHELL; BlockPos pos = new BlockPos(room.getX() + x, y + dy, room.getZ() + z); world.setBlock(pos, block.defaultBlockState(), 3); session.blocks.add(new Placed(pos, block)); }
        for (int i = 0; i < 4; i++) { UUID prop = PropManager.spawn(world, PropManager.MATERIALS.get(i), i == 1 ? 4.0F : 2.0F, new BlockPos(room.getX() - 3 + i * 2, y, room.getZ() - 2)); session.props.add(prop); }
        from.teleportTo(world, room.getX() - 2.5, y, room.getZ() + 0.5, from.getYRot(), from.getXRot()); target.teleportTo(world, room.getX() + 2.5, y, room.getZ() + 0.5, target.getYRot(), target.getXRot());
    }
    private static void decline(ServerPlayer target) { Invite invite = PENDING.remove(target.getUUID()); target.displayClientMessage(Component.literal(invite != null ? "Приглашение отклонено" : "Приглашений нет"), false); }
    public static void stopFor(ServerPlayer player, String reason) { Session session = ACTIVE.get(player.getUUID()); if (session != null) finish(session, reason); }
    private static void finish(Session session, String reason) {
        for (UUID id : new ArrayList<>(session.members)) ACTIVE.remove(id);
        for (Map.Entry<UUID, MemberState> entry : session.previous.entrySet()) {
            ServerPlayer player = session.server.getPlayerList().getPlayer(entry.getKey());
            if (player != null) { MemberState previous = entry.getValue(); player.stopRiding(); clearRestoreTag(player); SizeCraft.setScale(player, previous.scale()); player.teleportTo(previous.level(), previous.position().x, previous.position().y, previous.position().z, player.getYRot(), player.getXRot()); SizeCraft.syncAll(session.server, player); player.displayClientMessage(Component.literal(reason), false); sendStatus(player); }
        }
        for (Placed placed : session.blocks) if (session.server.overworld().getBlockState(placed.pos()).is(placed.block())) session.server.overworld().removeBlock(placed.pos(), false);
        for (UUID prop : session.props) for (ServerLevel level : session.server.getAllLevels()) { net.minecraft.world.entity.Entity entity = level.getEntity(prop); if (entity != null) entity.discard(); }
    }
    public static void open(ServerPlayer player) { sendStatus(player); ServerPlayNetworking.send(player, SizeCraft.OPEN_SESSION_PACKET, new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer())); }
    private static void sendStatus(ServerPlayer player) { FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer()); buf.writeUtf(status(player)); ServerPlayNetworking.send(player, SizeCraft.SESSION_STATUS_PACKET, buf); }
    private static String status(ServerPlayer player) { Session session = ACTIVE.get(player.getUUID()); if (session != null) return "Активна: «" + SCENARIOS[session.scenario] + "» | осталось примерно " + Math.max(1, (session.endAt - System.currentTimeMillis()) / 60_000L) + " мин."; Invite invite = PENDING.get(player.getUUID()); if (invite != null) return "Приглашение от " + invite.fromName() + ": «" + SCENARIOS[invite.scenario] + "»"; return "Сессий нет. Выбери сценарий и пригласи игрока."; }
    private static void saveRestoreTag(ServerPlayer player, MemberState state) { var tag = ((PersistentDataAccess) player).sizecraft$getPersistentData(); tag.putBoolean("SessionRestore", true); tag.putFloat("SessionRestoreScale", state.scale()); tag.putDouble("SessionRestoreX", state.position().x); tag.putDouble("SessionRestoreY", state.position().y); tag.putDouble("SessionRestoreZ", state.position().z); }
    private static void clearRestoreTag(ServerPlayer player) { var tag = ((PersistentDataAccess) player).sizecraft$getPersistentData(); tag.remove("SessionRestore"); }
    private static void restoreAfterJoin(ServerPlayer player) { var tag = ((PersistentDataAccess) player).sizecraft$getPersistentData(); if (!tag.getBoolean("SessionRestore") || ACTIVE.containsKey(player.getUUID())) return; tag.remove("SessionRestore"); float scale = tag.getFloat("SessionRestoreScale"); Vec3 position = new Vec3(tag.getDouble("SessionRestoreX"), tag.getDouble("SessionRestoreY"), tag.getDouble("SessionRestoreZ")); ServerLevel level = player.getServer().overworld(); SizeCraft.setScale(player, scale); player.teleportTo(level, position.x, position.y, position.z, player.getYRot(), player.getXRot()); SizeCraft.syncAll(player.getServer(), player); }
    private static ServerPlayer findOther(Session session, ServerPlayer player) { if (player == null) return null; for (UUID id : session.members) if (!id.equals(player.getUUID())) return session.server.getPlayerList().getPlayer(id); return null; }
    private static int bits(int... types) { int mask = 0; for (int type : types) mask |= 1 << type; return mask; }
}

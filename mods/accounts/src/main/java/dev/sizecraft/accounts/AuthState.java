package dev.sizecraft.accounts;
import net.minecraft.server.level.ServerPlayer;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
public final class AuthState {
    public static final class Pending {
        public final double x, y, z; public final long deadline;
        public Pending(ServerPlayer player, long deadline) { this.x = player.getX(); this.y = player.getY(); this.z = player.getZ(); this.deadline = deadline; }
    }
    private static final Set<UUID> AUTHENTICATED = ConcurrentHashMap.newKeySet(); private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();
    private AuthState() {}
    public static void pending(ServerPlayer player) { AUTHENTICATED.remove(player.getUUID()); PENDING.put(player.getUUID(), new Pending(player, System.currentTimeMillis() + 20_000L)); }
    public static void authenticate(ServerPlayer player) { PENDING.remove(player.getUUID()); AUTHENTICATED.add(player.getUUID()); }
    public static void remove(ServerPlayer player) { PENDING.remove(player.getUUID()); AUTHENTICATED.remove(player.getUUID()); }
    public static boolean isAllowed(ServerPlayer player) { return !AccountsConfig.get().requireAuth || AUTHENTICATED.contains(player.getUUID()); }
    public static Map<UUID, Pending> pendingPlayers() { return PENDING; }
}

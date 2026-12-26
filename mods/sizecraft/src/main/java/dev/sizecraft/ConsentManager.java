package dev.sizecraft;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ConsentManager {
    public static final String[] NAMES = {"Переноска", "Карман", "Банка", "Верёвка", "Бросок", "Чужой размер", "Наступание"};
    public static final int CARRY = 0, POCKET = 1, JAR = 2, ROPE = 3, THROW = 4, SIZE_CHANGE = 5, STEP_DAMAGE = 6;

    private ConsentManager() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SizeCraft.CONSENT_PACKET, (server, player, handler, buf, sender) -> {
            byte value = buf.readByte();
            server.execute(() -> {
                if (value == -1) {
                    open(player);
                    return;
                }
                if (value >= 0 && value < 7) {
                    ScaleAccess access = (ScaleAccess) player;
                    access.sizecraft$setConsentMask(dev.sizecraft.config.ScaleMath.toggleMask(access.sizecraft$getConsentMask(), value));
                    sendInfo(player);
                }
            });
        });
    }

    public static void open(ServerPlayer player) {
        sendInfo(player);
        ServerPlayNetworking.send(player, SizeCraft.OPEN_CONSENT_PACKET, new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer()));
    }

    public static void sendInfo(ServerPlayer player) {
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buf.writeInt(((ScaleAccess) player).sizecraft$getConsentMask());
        ServerPlayNetworking.send(player, SizeCraft.CONSENT_INFO_PACKET, buf);
    }

    public static boolean can(ServerPlayer actor, ServerPlayer target, int type) {
        if (actor == null || target == null || actor == target || target.isSpectator()) return false;
        if (!PlayerInteractions.enabled(target)) return false;
        if ((((ScaleAccess) target).sizecraft$getConsentMask() & (1 << type)) == 0) return false;
        return SessionManager.allows(actor, target, type);
    }

    public static void messageMissing(ServerPlayer player, int type) {
        player.displayClientMessage(Component.literal("Нет согласия на «" + NAMES[type] + "» (меню /size consent)"), true);
    }
}

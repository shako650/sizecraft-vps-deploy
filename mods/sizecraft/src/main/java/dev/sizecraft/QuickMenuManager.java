package dev.sizecraft;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class QuickMenuManager {
    private QuickMenuManager() {}
    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SizeCraft.QUICK_MENU_PACKET, (server, player, handler, buf, sender) -> {
            byte action = buf.readByte();
            server.execute(() -> execute(player, action));
        });
    }
    private static void execute(ServerPlayer player, byte action) {
        ScaleAccess access = (ScaleAccess) player;
        switch (action) {
            case 0 -> SizeRanks.self(player, 1.0F, false);
            case 1 -> SizeRanks.self(player, 0.5F, false);
            case 2 -> SizeRanks.self(player, 0.25F, false);
            case 3 -> SizeRanks.self(player, 0.0625F, false);
            case 4 -> SizeRanks.self(player, 2.0F, false);
            case 5 -> SizeRanks.self(player, 4.0F, false);
            case 6 -> SizeRanks.self(player, 1.0F, true);
            case 7 -> ConsentManager.open(player);
            case 8 -> {
                boolean enabled = !access.sizecraft$areInteractionsEnabled();
                access.sizecraft$setInteractionsEnabled(enabled);
                player.displayClientMessage(Component.literal("Взаимодействия: " + (enabled ? "включены" : "выключены")), false);
            }
            case 9 -> SizeCommands.activateDome(player);
            case 10 -> {
                boolean enabled = !access.sizecraft$isAutoClimbEnabled();
                access.sizecraft$setAutoClimbEnabled(enabled);
                player.displayClientMessage(Component.literal("Авто-карабкание: " + (enabled ? "включено" : "выключено")), false);
            }
            case 11 -> {
                boolean saved = SizeRanks.savePreset(player, "quick");
                player.displayClientMessage(Component.literal(saved ? "Быстрый пресет сохранён" : "Лимит пресетов исчерпан"), false);
            }
            case 12 -> {
                float scale = SizeRanks.preset(player, "quick");
                if (Float.isNaN(scale)) player.displayClientMessage(Component.literal("Сначала сохрани быстрый пресет"), true);
                else SizeRanks.self(player, scale, false);
            }
        }
    }
}

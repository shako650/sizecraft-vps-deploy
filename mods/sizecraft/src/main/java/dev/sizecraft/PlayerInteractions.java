package dev.sizecraft;

import dev.sizecraft.containment.ContainmentInteractions;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class PlayerInteractions {
    private PlayerInteractions() {}

    public static void register() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (level.isClientSide || hand != InteractionHand.MAIN_HAND || !(entity instanceof ServerPlayer target)) return InteractionResult.PASS;
            if (!player.getMainHandItem().isEmpty() || !canInteract(player, target)) return InteractionResult.PASS;
            float ratio = SizeCraft.getScale(player) / SizeCraft.getScale(target);
            if (player.isShiftKeyDown() && ratio >= 4.0F && player instanceof ServerPlayer actor && ConsentManager.can(actor, target, ConsentManager.CARRY)) {
                if (target.getVehicle() == null && player.getVehicle() == null && player.getPassengers().isEmpty()) {
                    target.startRiding(player, true);
                    messageBoth(player, target, player.getGameProfile().getName() + " поднял(а) " + target.getGameProfile().getName());
                    return InteractionResult.SUCCESS;
                }
            }
            if (player.isShiftKeyDown() && ratio <= 0.25F) {
                if (player.getVehicle() == null && target.getVehicle() == null && target.getPassengers().isEmpty()) {
                    player.startRiding(target, true);
                    messageBoth(player, target, player.getGameProfile().getName() + " забрался(лась) на плечи " + target.getGameProfile().getName());
                    return InteractionResult.SUCCESS;
                }
            }
            if (!player.isShiftKeyDown() && ratio >= 4.0F) {
                hearts(target);
                messageBoth(player, target, player.getGameProfile().getName() + " погладил(а) " + target.getGameProfile().getName());
                return InteractionResult.SUCCESS;
            }
            if (!player.isShiftKeyDown() && ratio <= 0.25F) {
                hearts(target);
                messageBoth(player, target, player.getGameProfile().getName() + " обнял(а) " + target.getGameProfile().getName());
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
        ServerPlayNetworking.registerGlobalReceiver(SizeCraft.ACTION_PACKET, (server, player, handler, buf, sender) -> server.execute(() -> handleAction(player)));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (oldPlayer instanceof ScaleAccess oldAccess && newPlayer instanceof ScaleAccess newAccess) {
                newAccess.sizecraft$setScale(oldAccess.sizecraft$getScale());
                newAccess.sizecraft$setInteractionsEnabled(oldAccess.sizecraft$areInteractionsEnabled());
                newAccess.sizecraft$setRank(oldAccess.sizecraft$getRank());
                newAccess.sizecraft$setPvpEnabled(oldAccess.sizecraft$isPvpEnabled());
                newAccess.sizecraft$setCaptureAllowed(oldAccess.sizecraft$isCaptureAllowed());
                newAccess.sizecraft$setAutoClimbEnabled(oldAccess.sizecraft$isAutoClimbEnabled());
                newAccess.sizecraft$setConsentMask(oldAccess.sizecraft$getConsentMask());
                newAccess.sizecraft$setNextChangeAt(oldAccess.sizecraft$getNextChangeAt());
                newAccess.sizecraft$setPresets(oldAccess.sizecraft$getPresets());
            }
        });
    }
    public static boolean canInteract(Player actor, Player target) { return enabled(actor) && enabled(target) && actor != target && !actor.isSpectator() && !target.isSpectator(); }
    public static boolean enabled(Player player) { return !(player instanceof ScaleAccess access) || access.sizecraft$areInteractionsEnabled(); }
    private static void handleAction(ServerPlayer player) {
        if (ContainmentInteractions.handleR(player)) return;
        if (player.getVehicle() instanceof Player vehicle) {
            player.stopRiding(); messageBoth(player, vehicle, player.getGameProfile().getName() + " спрыгнул(а) с плеч"); return;
        }
        for (Entity passenger : player.getPassengers()) {
            if (!(passenger instanceof ServerPlayer tiny)) continue;
            tiny.stopRiding();
            if (!player.isShiftKeyDown() && ConsentManager.can(player, tiny, ConsentManager.THROW)) {
                Vec3 throwVelocity = player.getLookAngle().scale(1.25).add(0.0, 0.35, 0.0);
                tiny.setDeltaMovement(throwVelocity); tiny.hurtMarked = true;
                messageBoth(player, tiny, player.getGameProfile().getName() + " бросил(а) " + tiny.getGameProfile().getName());
            } else messageBoth(player, tiny, player.getGameProfile().getName() + " аккуратно посадил(а) " + tiny.getGameProfile().getName());
            return;
        }
        player.displayClientMessage(Component.literal("Сначала возьми мини-игрока: Shift + ПКМ по нему пустой рукой"), true);
    }
    private static void hearts(Player target) {
        if (target.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + target.getBbHeight() + 0.25, target.getZ(), 5, 0.3, 0.2, 0.3, 0.05);
    }
    private static void messageBoth(Player first, Player second, String message) {
        first.displayClientMessage(Component.literal(message), true);
        second.displayClientMessage(Component.literal(message), true);
    }
}

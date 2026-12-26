package dev.sizecraft;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class PlayerAbilities {
    private static final java.util.Map<String, Long> NEXT_STEP_HIT = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<java.util.UUID, Long> NEXT_CLIMB_MESSAGE = new java.util.concurrent.ConcurrentHashMap<>();
    private PlayerAbilities() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SizeCraft.SIZE_KEY_PACKET, (server, player, handler, buf, sender) -> {
            byte action = buf.readByte();
            server.execute(() -> {
                float scale = SizeCraft.getScale(player);
                if (action == 0) scale /= 1.25F;
                if (action == 1) scale *= 1.25F;
                if (action == 2) {
                    SizeRanks.self(player, 1.0F, true);
                    return;
                }
                SizeRanks.self(player, scale, false);
            });
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                float scale = SizeCraft.getScale(player);
                boolean autoClimb = !(player instanceof ScaleAccess access) || access.sizecraft$isAutoClimbEnabled();
                if (scale < 1.0F && autoClimb && player.horizontalCollision) {
                    Vec3 motion = player.getDeltaMovement();
                    float climb = Math.min(0.3F, Math.max(0.06F, scale * 0.5F));
                    player.setDeltaMovement(motion.x, player.isShiftKeyDown() ? climb * 0.35F : climb, motion.z);
                    player.fallDistance = 0.0F;
                    long now = System.currentTimeMillis();
                    if (NEXT_CLIMB_MESSAGE.getOrDefault(player.getUUID(), 0L) < now) {
                        NEXT_CLIMB_MESSAGE.put(player.getUUID(), now + 4000L);
                        player.displayClientMessage(Component.literal("Карабкание: продолжай идти вперёд, Shift — медленнее"), true);
                    }
                }
            }
            if (server.getTickCount() % 10 == 0) {
                for (ServerPlayer target : server.getPlayerList().getPlayers()) {
                    if (!PlayerInteractions.enabled(target) || target.isPassenger()) continue;
                    for (ServerPlayer attacker : server.getPlayerList().getPlayers()) {
                        float targetScale = SizeCraft.getScale(target);
                        float attackerScale = SizeCraft.getScale(attacker);
                        if (attacker == target || attackerScale <= targetScale * 1.5F || !ConsentManager.can(attacker, target, ConsentManager.STEP_DAMAGE)) continue;
                        double top = target.getY() + target.getBbHeight();
                        if (attacker.getY() < target.getY() + target.getBbHeight() * 0.5 || attacker.getY() > top + 0.25) continue;
                        if (!target.getBoundingBox().inflate(0.06).intersects(attacker.getBoundingBox())) continue;
                        String key = target.getUUID() + ":" + attacker.getUUID();
                        long now = System.currentTimeMillis();
                        if (NEXT_STEP_HIT.getOrDefault(key, 0L) > now) continue;
                        NEXT_STEP_HIT.put(key, now + dev.sizecraft.config.ConfigManager.get().stepDamageCooldownMs);
                        float damage = dev.sizecraft.config.ScaleMath.stepDamage(targetScale, attackerScale, dev.sizecraft.config.ConfigManager.get());
                        target.hurt(attacker.damageSources().playerAttack(attacker), damage);
                        break;
                    }
                }
            }
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (!level.isClientSide && SizeCraft.getScale(player) >= 2.0F && entity instanceof LivingEntity target) {
                float scale = SizeCraft.getScale(player);
                Vec3 push = target.position().subtract(player.position()).normalize().scale(Math.min(1.5, scale * 0.2));
                target.setDeltaMovement(target.getDeltaMovement().add(push.x, Math.min(0.8, scale * 0.08), push.z));
                target.hurtMarked = true;
            }
            return InteractionResult.PASS;
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player && source == player.damageSources().fall()) {
                float scale = SizeCraft.getScale(player);
                if (scale >= 2.0F && player.fallDistance > 3.0F && player.level() instanceof ServerLevel level) {
                    slam(player, level, scale);
                }
            }
            return true;
        });
    }

    private static void slam(ServerPlayer player, ServerLevel level, float scale) {
        double radius = Math.min(8.0, scale * 1.5);
        float damage = (float) Math.min(24.0, scale * 2.0);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius), e -> e != player)) {
            target.hurt(player.damageSources().playerAttack(player), damage);
            Vec3 away = target.position().subtract(player.position()).normalize();
            target.setDeltaMovement(target.getDeltaMovement().add(away.x * 1.2, 0.5, away.z * 1.2));
            target.hurtMarked = true;
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY(), player.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.5F, 0.7F);
        player.displayClientMessage(Component.literal("Удар по земле!"), true);
    }
}

package dev.sizecraft.mixin;
import dev.sizecraft.ScaleAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.phys.Vec3;
@Mixin(Player.class)
public abstract class PlayerEntityMixin implements ScaleAccess {
    @Unique private float sizecraft$scale = 1.0F;
    @Unique private boolean sizecraft$interactionsEnabled = true, sizecraft$pvpEnabled = false, sizecraft$captureAllowed = false, sizecraft$autoClimbEnabled = true;
    @Unique private int sizecraft$rank = 0, sizecraft$consentMask = 65;
    @Unique private long sizecraft$nextChangeAt = 0L;
    @Unique private CompoundTag sizecraft$presets = new CompoundTag();
    @Override public float sizecraft$getScale() { return sizecraft$scale; }
    @Override public boolean sizecraft$areInteractionsEnabled() { return sizecraft$interactionsEnabled; }
    @Override public void sizecraft$setInteractionsEnabled(boolean enabled) { sizecraft$interactionsEnabled = enabled; }
    @Override public int sizecraft$getRank() { return sizecraft$rank; }
    @Override public void sizecraft$setRank(int rank) { sizecraft$rank = Mth.clamp(rank, 0, 3); }
    @Override public boolean sizecraft$isPvpEnabled() { return sizecraft$pvpEnabled; }
    @Override public void sizecraft$setPvpEnabled(boolean enabled) { sizecraft$pvpEnabled = enabled; }
    @Override public boolean sizecraft$isCaptureAllowed() { return sizecraft$captureAllowed; }
    @Override public void sizecraft$setCaptureAllowed(boolean enabled) { sizecraft$captureAllowed = enabled; }
    @Override public boolean sizecraft$isAutoClimbEnabled() { return sizecraft$autoClimbEnabled; }
    @Override public void sizecraft$setAutoClimbEnabled(boolean enabled) { sizecraft$autoClimbEnabled = enabled; }
    @Override public int sizecraft$getConsentMask() { return sizecraft$consentMask; }
    @Override public void sizecraft$setConsentMask(int mask) { sizecraft$consentMask = mask; }
    @Override public long sizecraft$getNextChangeAt() { return sizecraft$nextChangeAt; }
    @Override public void sizecraft$setNextChangeAt(long timestamp) { sizecraft$nextChangeAt = timestamp; }
    @Override public CompoundTag sizecraft$getPresets() { return sizecraft$presets; }
    @Override public void sizecraft$setPresets(CompoundTag presets) { sizecraft$presets = presets.copy(); }
    @Override public void sizecraft$setScale(float scale) { Player self = (Player) (Object) this; float previousScale = sizecraft$scale; dev.sizecraft.config.ConfigManager.Values cfg = dev.sizecraft.config.ConfigManager.get(); sizecraft$scale = Mth.clamp(scale, cfg.minScale, cfg.maxScale); double statMultiplier = Math.min(cfg.maxAttackMultiplier, dev.sizecraft.config.ScaleMath.attackDamage(sizecraft$scale, cfg)); if (self.getAttribute(Attributes.MAX_HEALTH) != null) self.getAttribute(Attributes.MAX_HEALTH).setBaseValue(cfg.maxHealth); if (self.getAttribute(Attributes.MOVEMENT_SPEED) != null) self.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(cfg.baseSpeed); if (self.getAttribute(Attributes.ATTACK_DAMAGE) != null) self.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(1.0 * statMultiplier); float step = dev.sizecraft.config.ScaleMath.stepHeight(sizecraft$scale, cfg); self.setMaxUpStep(step); self.refreshDimensions(); if (Float.compare(previousScale, sizecraft$scale) != 0) { Vec3 motion = self.getDeltaMovement(); self.setDeltaMovement(0.0, motion.y, 0.0); } }
    @Inject(method = "getSpeed", at = @At("RETURN"), cancellable = true) private void sizecraft$scaleSpeed(CallbackInfoReturnable<Float> cir) { float factor = dev.sizecraft.config.ScaleMath.speedFactor(sizecraft$scale, dev.sizecraft.config.ConfigManager.get()); cir.setReturnValue(cir.getReturnValue() * factor); }
    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true) private void sizecraft$scalePlayerDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) { cir.setReturnValue(cir.getReturnValue().scale(sizecraft$scale)); }
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL")) private void sizecraft$save(CompoundTag tag, CallbackInfo ci) { tag.putFloat("SizeCraftScale", sizecraft$scale); tag.putBoolean("SizeCraftInteractions", sizecraft$interactionsEnabled); tag.putInt("SizeCraftRank", sizecraft$rank); tag.putBoolean("SizeCraftPvp", sizecraft$pvpEnabled); tag.putBoolean("SizeCraftCapture", sizecraft$captureAllowed); tag.putBoolean("SizeCraftAutoClimb", sizecraft$autoClimbEnabled); tag.putInt("SizeCraftConsentMask", sizecraft$consentMask); tag.putLong("SizeCraftNextChange", sizecraft$nextChangeAt); tag.put("SizeCraftPresets", sizecraft$presets.copy()); }
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL")) private void sizecraft$read(CompoundTag tag, CallbackInfo ci) { sizecraft$setScale(tag.contains("SizeCraftScale") ? tag.getFloat("SizeCraftScale") : 1.0F); sizecraft$interactionsEnabled = !tag.contains("SizeCraftInteractions") || tag.getBoolean("SizeCraftInteractions"); sizecraft$rank = Mth.clamp(tag.getInt("SizeCraftRank"), 0, 3); sizecraft$pvpEnabled = tag.getBoolean("SizeCraftPvp"); sizecraft$captureAllowed = tag.getBoolean("SizeCraftCapture"); sizecraft$autoClimbEnabled = tag.contains("SizeCraftAutoClimb") ? tag.getBoolean("SizeCraftAutoClimb") : dev.sizecraft.config.ConfigManager.get().autoClimbDefault; sizecraft$consentMask = tag.contains("SizeCraftConsentMask") ? tag.getInt("SizeCraftConsentMask") : dev.sizecraft.config.ConfigManager.get().consentDefaultMask; sizecraft$nextChangeAt = tag.getLong("SizeCraftNextChange"); if (tag.contains("SizeCraftPresets")) sizecraft$presets = tag.getCompound("SizeCraftPresets").copy(); }
}

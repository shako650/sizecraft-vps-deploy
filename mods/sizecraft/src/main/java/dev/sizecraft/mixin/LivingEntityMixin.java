package dev.sizecraft.mixin;
import dev.sizecraft.ScaleAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "calculateFallDamage(FF)I", at = @At("RETURN"), cancellable = true) private void sizecraft$softFall(float distance, float multiplier, CallbackInfoReturnable<Integer> cir) { if (this instanceof ScaleAccess access && access.sizecraft$getScale() < 1.0F) { float scale = access.sizecraft$getScale(); cir.setReturnValue((int) (cir.getReturnValue() * scale * scale)); } }
    @Inject(method = "getVisibilityPercent", at = @At("RETURN"), cancellable = true) private void sizecraft$stealth(Entity viewer, CallbackInfoReturnable<Double> cir) { if (this instanceof ScaleAccess access && access.sizecraft$getScale() < 1.0F) cir.setReturnValue(cir.getReturnValue() * access.sizecraft$getScale()); }
    @Inject(method = "updateWalkAnimation", at = @At("HEAD"), cancellable = true) private void sizecraft$boostWalkAnimation(float distance, CallbackInfo ci) { if (this instanceof ScaleAccess access && access.sizecraft$getScale() < 1.0F) { float boosted = dev.sizecraft.config.ScaleMath.walkAnimationTarget(distance, access.sizecraft$getScale()); ((LivingEntity) (Object) this).walkAnimation.update(boosted, 0.4F); ci.cancel(); } }
    @Inject(method = "getJumpPower", at = @At("RETURN"), cancellable = true) private void sizecraft$scaleJumpPower(CallbackInfoReturnable<Float> cir) { if (this instanceof ScaleAccess access) { float factor = dev.sizecraft.config.ScaleMath.jumpFactor(access.sizecraft$getScale(), dev.sizecraft.config.ConfigManager.get()); cir.setReturnValue(cir.getReturnValue() * factor); } }
}

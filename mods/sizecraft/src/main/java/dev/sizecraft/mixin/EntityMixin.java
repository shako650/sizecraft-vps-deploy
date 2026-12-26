package dev.sizecraft.mixin;
import dev.sizecraft.ScaleAccess;
import dev.sizecraft.PersistentDataAccess;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Unique;
import dev.sizecraft.pet.BasePet;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Entity.class)
public abstract class EntityMixin implements PersistentDataAccess {
    @Unique private final CompoundTag sizecraft$persistentData = new CompoundTag();
    @Override public CompoundTag sizecraft$getPersistentData() { return sizecraft$persistentData; }
    @Inject(method = "save", at = @At("RETURN")) private void sizecraft$savePersistent(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) { tag.put("SizeCraftPersistent", sizecraft$persistentData.copy()); }
    @Inject(method = "load", at = @At("TAIL")) private void sizecraft$loadPersistent(CompoundTag tag, CallbackInfo ci) { if (tag.contains("SizeCraftPersistent")) sizecraft$persistentData.merge(tag.getCompound("SizeCraftPersistent")); }
    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true) private void sizecraft$scaleDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) { if (this instanceof ScaleAccess access) { EntityDimensions scaled = cir.getReturnValue().scale(access.sizecraft$getScale()); if ((Object) this instanceof BasePet) scaled = EntityDimensions.scalable(Math.max(0.25F, scaled.width), Math.max(0.25F, scaled.height)); cir.setReturnValue(scaled); } }
    @Inject(method = "getEyeHeight()F", at = @At("RETURN"), cancellable = true) private void sizecraft$scaleEyeHeight(CallbackInfoReturnable<Float> cir) { if (this instanceof ScaleAccess access) cir.setReturnValue(cir.getReturnValue() * access.sizecraft$getScale()); }
    @Inject(method = "getPassengersRidingOffset()D", at = @At("HEAD"), cancellable = true) private void sizecraft$shoulderRide(CallbackInfoReturnable<Double> cir) { if ((Object) this instanceof Player player) cir.setReturnValue(player.getBbHeight() * 0.85); }
    @Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true) private void sizecraft$quietSteps(BlockPos pos, BlockState state, CallbackInfo ci) { if (this instanceof ScaleAccess access && access.sizecraft$getScale() <= 0.25F) ci.cancel(); }
}

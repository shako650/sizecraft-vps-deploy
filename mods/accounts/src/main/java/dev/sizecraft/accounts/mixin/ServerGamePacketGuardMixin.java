package dev.sizecraft.accounts.mixin;
import dev.sizecraft.accounts.AuthState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketGuardMixin {
    @Inject(method = {"handleMovePlayer", "handlePlayerAction", "handleUseItemOn", "handleUseItem", "handleInteract", "handleChat", "handleContainerClick", "handleSetCreativeModeSlot", "handlePickItem", "handlePlayerCommand", "handleSignUpdate"}, at = @At("HEAD"), cancellable = true)
    private void sizecraft$blockUntilAuthenticated(CallbackInfo ci) { ServerPlayer player = ((ServerGamePacketListenerImpl) (Object) this).player; if (!AuthState.isAllowed(player)) ci.cancel(); }
}

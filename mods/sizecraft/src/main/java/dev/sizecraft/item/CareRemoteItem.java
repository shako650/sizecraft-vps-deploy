package dev.sizecraft.item;
import dev.sizecraft.SizeCraft;
import dev.sizecraft.terrarium.TerrariumManager;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
public class CareRemoteItem extends Item {
    public CareRemoteItem(Properties properties) { super(properties); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer owner) { for (ItemStack stack : owner.getInventory().items) if (stack.is(SizeCraft.TERRARIUM)) { TerrariumManager.sendInfo(owner, stack); ServerPlayNetworking.send(owner, SizeCraft.OPEN_CARE_PACKET, new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer())); return InteractionResultHolder.success(player.getItemInHand(hand)); } owner.displayClientMessage(Component.literal("В инвентаре нет терариума"), true); }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }
}

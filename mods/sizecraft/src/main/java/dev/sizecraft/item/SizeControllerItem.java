package dev.sizecraft.item;
import dev.sizecraft.ConsentManager;
import dev.sizecraft.SessionManager;
import dev.sizecraft.SizeCommands;
import dev.sizecraft.SizeCraft;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
public class SizeControllerItem extends Item {
    public SizeControllerItem(Properties properties) { super(properties); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) { if (player instanceof ServerPlayer owner) { if (owner.isShiftKeyDown()) ConsentManager.open(owner); else ServerPlayNetworking.send(owner, SizeCraft.OPEN_QUICK_MENU_PACKET, new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer())); } return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide()); }
    @Override public InteractionResult useOn(UseOnContext context) { if (context.getPlayer() instanceof ServerPlayer owner && !owner.isShiftKeyDown()) return SizeCommands.activateDome(owner) == 1 ? InteractionResult.SUCCESS : InteractionResult.FAIL; return InteractionResult.PASS; }
    @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) { if (!(player instanceof ServerPlayer owner) || !(entity instanceof ServerPlayer target) || owner == target) return InteractionResult.PASS; if (owner.isShiftKeyDown()) { ConsentManager.open(owner); return InteractionResult.SUCCESS; } FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer()); buf.writeUtf(target.getGameProfile().getName()); ServerPlayNetworking.send(owner, SizeCraft.SESSION_TARGET_PACKET, buf); SessionManager.open(owner); owner.displayClientMessage(Component.literal("Приглашение для " + target.getGameProfile().getName()), false); return InteractionResult.SUCCESS; }
}

package dev.sizecraft.item;
import dev.sizecraft.containment.ContainmentInteractions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
public class RopeItem extends Item {
    public RopeItem(Properties properties) { super(properties); }
    @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) { if (!(player instanceof ServerPlayer holder) || !(entity instanceof ServerPlayer target)) return InteractionResult.PASS; if (!ContainmentInteractions.rope(holder, target)) { holder.displayClientMessage(Component.literal("Игрок удерживается, запретил взаимодействия или не включил /size capture"), true); return InteractionResult.FAIL; } return InteractionResult.SUCCESS; }
}

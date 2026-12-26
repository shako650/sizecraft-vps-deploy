package dev.sizecraft.item;
import dev.sizecraft.SizeCraft;
import dev.sizecraft.SizeRanks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
public class SizeItem extends Item {
    public enum Mode { SHRINK, GROW, RESET }
    private final Mode mode;
    public SizeItem(Properties properties, Mode mode) { super(properties); this.mode = mode; }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) { if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) apply(serverPlayer, serverPlayer); return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide()); }
    @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) { if (!(entity instanceof ServerPlayer target) || !(player instanceof ServerPlayer actor)) return InteractionResult.PASS; apply(actor, target); return InteractionResult.sidedSuccess(false); }
    private void apply(ServerPlayer actor, ServerPlayer target) { float scale = SizeCraft.getScale(target); if (mode == Mode.SHRINK) scale /= 1.25F; if (mode == Mode.GROW) scale *= 1.25F; if (mode == Mode.RESET) scale = 1.0F; boolean success = actor == target ? SizeRanks.self(actor, scale, mode == Mode.RESET) : SizeRanks.other(actor, target, scale, false); if (success) actor.getCooldowns().addCooldown(this, 10); }
}

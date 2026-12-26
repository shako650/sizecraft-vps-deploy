package dev.sizecraft.prop;
import dev.sizecraft.SizeCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import java.util.List;
public class PropWandItem extends Item {
    public PropWandItem(Properties properties) { super(properties); }
    @Override public InteractionResult useOn(UseOnContext context) { if (context.getPlayer() instanceof ServerPlayer player) { ItemStack stack = player.getItemInHand(context.getHand()); if (player.isShiftKeyDown()) { cycleScale(stack); player.displayClientMessage(Component.literal("Размер пропса: " + PropManager.describe(stack)), true); return InteractionResult.SUCCESS; } int material = stack.hasTag() ? stack.getTag().getInt("PropMaterial") % PropManager.MATERIALS.size() : 0; int scaleIndex = stack.hasTag() ? stack.getTag().getInt("PropScaleIndex") % PropManager.SCALES.length : 1; BlockPos pos = context.getClickedPos().relative(context.getClickedFace()); java.util.UUID id = PropManager.spawn(player.level(), PropManager.MATERIALS.get(material), PropManager.SCALES[scaleIndex], pos); dev.sizecraft.SessionManager.trackProp(player, id); player.displayClientMessage(Component.literal("Поставлен пропс " + PropManager.describe(stack)), true); } return InteractionResult.sidedSuccess(context.getLevel().isClientSide()); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) { if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) { ItemStack stack = player.getItemInHand(hand); if (player.isShiftKeyDown()) cycleScale(stack); else cycleMaterial(stack); serverPlayer.displayClientMessage(Component.literal("Пропс: " + PropManager.describe(stack)), true); } return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide()); }
    private static void cycleMaterial(ItemStack stack) { stack.getOrCreateTag().putInt("PropMaterial", (stack.getTag().getInt("PropMaterial") + 1) % PropManager.MATERIALS.size()); }
    private static void cycleScale(ItemStack stack) { stack.getOrCreateTag().putInt("PropScaleIndex", (stack.getTag().getInt("PropScaleIndex") + 1) % PropManager.SCALES.length); }
    @Override public Component getName(ItemStack stack) { return Component.literal("Мастер пропсов: " + PropManager.describe(stack)); }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) { lines.add(Component.literal("ПКМ по блоку — поставить, Shift+ПКМ — размер, ПКМ по воздуху — материал.")); lines.add(Component.literal("/size clearprops — удалить свои пропсы рядом")); }
}

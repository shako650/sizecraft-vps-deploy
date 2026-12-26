package dev.sizecraft.item;
import dev.sizecraft.SizeCraft;
import dev.sizecraft.terrarium.TerrariumManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
public class TerrariumUpgradeItem extends Item {
    public TerrariumUpgradeItem(Properties properties) { super(properties); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) { ItemStack upgrade = player.getItemInHand(hand); if (!level.isClientSide && player instanceof ServerPlayer owner) { for (int i = 0; i < owner.getInventory().items.size(); i++) { ItemStack source = owner.getInventory().items.get(i); if (!source.is(SizeCraft.JAR) && !source.is(SizeCraft.FILLED_JAR)) continue; ItemStack terrarium = new ItemStack(SizeCraft.TERRARIUM); if (source.hasTag()) terrarium.setTag(source.getTag().copy()); TerrariumItem.initialize(terrarium, owner); owner.getInventory().items.set(i, terrarium); upgrade.shrink(1); owner.displayClientMessage(Component.literal("Банка улучшена до терариума"), true); if (terrarium.getTag().contains("CapturedPlayer")) { ServerPlayer target = owner.getServer().getPlayerList().getPlayer(terrarium.getTag().getUUID("CapturedPlayer")); if (target != null) TerrariumManager.enter(owner, target, terrarium); } return InteractionResultHolder.success(upgrade); } owner.displayClientMessage(Component.literal("Сначала возьми банку в инвентарь"), true); } return InteractionResultHolder.sidedSuccess(upgrade, level.isClientSide()); }
}

package dev.sizecraft.item;
import dev.sizecraft.containment.ContainmentInteractions;
import dev.sizecraft.pet.BasePet;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
public class JarItem extends Item {
    public JarItem(Properties properties) { super(properties); }
    @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
        if (!(player instanceof ServerPlayer holder)) return InteractionResult.PASS;
        if (entity instanceof BasePet pet) { ItemStack filled = FilledJarItem.createPet(pet); if (!holder.getInventory().add(filled)) { holder.displayClientMessage(Component.literal("В инвентаре нет места для банки"), true); return InteractionResult.FAIL; } stack.shrink(1); pet.discard(); holder.displayClientMessage(Component.literal("Питомец помещён в переносной терариум"), true); return InteractionResult.SUCCESS; }
        if (!(entity instanceof ServerPlayer target)) return InteractionResult.PASS;
        if (!ContainmentInteractions.jar(holder, target)) { holder.displayClientMessage(Component.literal("Нужна разница 4x и /size capture у цели"), true); return InteractionResult.FAIL; }
        ItemStack filled = FilledJarItem.create(target);
        if (!holder.getInventory().add(filled)) { ContainmentInteractions.release(target); holder.displayClientMessage(Component.literal("В инвентаре нет места для банки"), true); return InteractionResult.FAIL; }
        stack.shrink(1); holder.displayClientMessage(Component.literal(target.getGameProfile().getName() + " помещён в банку"), true); return InteractionResult.SUCCESS;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer holder) { java.util.List<BasePet> pets = level.getEntitiesOfClass(BasePet.class, player.getBoundingBox().inflate(3.0)); if (!pets.isEmpty()) { pets.sort(java.util.Comparator.comparingDouble(pet -> pet.distanceToSqr(player))); BasePet pet = pets.get(0); ItemStack filled = FilledJarItem.createPet(pet); if (holder.getInventory().add(filled)) { stack.shrink(1); pet.discard(); holder.displayClientMessage(Component.literal("Питомец помещён в банку"), true); } } }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}

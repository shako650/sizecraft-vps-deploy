package dev.sizecraft.item;
import dev.sizecraft.SizeCraft;
import dev.sizecraft.containment.ContainmentInteractions;
import dev.sizecraft.pet.BasePet;
import dev.sizecraft.terrarium.TerrariumManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.List;
import java.util.UUID;
public class TerrariumItem extends Item {
    public TerrariumItem(Properties properties) { super(properties); }
    public static void initialize(ItemStack stack, ServerPlayer owner) { CompoundTag tag = stack.getOrCreateTag(); if (!tag.contains("TerrariumId")) tag.putUUID("TerrariumId", UUID.randomUUID()); if (!tag.contains("Hunger")) { tag.putInt("Hunger", 100); tag.putInt("Mood", 80); tag.putInt("Comfort", 50); tag.putInt("Trust", 0); } if (owner != null && !tag.contains("Owner")) tag.putUUID("Owner", owner.getUUID()); }
    @Override public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) { if (!(player instanceof ServerPlayer owner)) return InteractionResult.PASS; initialize(stack, owner); CompoundTag tag = stack.getTag(); if (entity instanceof BasePet pet) { addPet(owner, pet, stack); return InteractionResult.SUCCESS; } if (!(entity instanceof ServerPlayer target) || tag.contains("CapturedPlayer")) return InteractionResult.PASS; if (!ContainmentInteractions.canCapture(owner, target)) { owner.displayClientMessage(Component.literal("Нужна разница 4x и /size capture у жильца"), true); return InteractionResult.FAIL; } tag.putUUID("CapturedPlayer", target.getUUID()); tag.putString("CapturedName", target.getGameProfile().getName()); tag.putUUID("Owner", owner.getUUID()); TerrariumManager.enter(owner, target, stack); return InteractionResult.SUCCESS; }
    private static void addPet(ServerPlayer owner, BasePet pet, ItemStack stack) { CompoundTag tag = stack.getOrCreateTag(); if (tag.contains("PetEntity")) return; tag.putUUID("PetEntity", pet.getUUID()); tag.putString("PetName", FilledJarItem.petName(pet)); tag.putString("PetType", net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).toString()); if (tag.getString("CapturedName").isEmpty()) tag.putString("CapturedName", FilledJarItem.petName(pet)); TerrariumManager.enterPet(owner, pet, stack); owner.displayClientMessage(Component.literal("Обитатель добавлен в терариум"), true); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) { ItemStack stack = player.getItemInHand(hand); if (!level.isClientSide && player instanceof ServerPlayer owner) { initialize(stack, owner); CompoundTag tag = stack.getTag(); if (tag.contains("CapturedPlayer")) { ServerPlayer target = owner.getServer().getPlayerList().getPlayer(tag.getUUID("CapturedPlayer")); if (target == null) owner.displayClientMessage(Component.literal("Жилец сейчас не в сети"), true); else if (TerrariumManager.isInside(target)) { owner.displayClientMessage(Component.literal(tag.getString("CapturedName") + " дома. Открой пульт для ухода"), true); TerrariumManager.sendInfo(owner, stack); } else TerrariumManager.enter(owner, target, stack); } else if (!tag.contains("PetEntity")) { java.util.List<BasePet> pets = owner.level().getEntitiesOfClass(BasePet.class, owner.getBoundingBox().inflate(4.0)); if (!pets.isEmpty()) { pets.sort(java.util.Comparator.comparingDouble(pet -> pet.distanceToSqr(owner))); addPet(owner, pets.get(0), stack); } else owner.displayClientMessage(Component.literal("Поблизости нет обитателя или мини-игрока"), true); } else owner.displayClientMessage(Component.literal("ПКМ терариумом по мини-игроку или обитателю"), true); } return InteractionResultHolder.sidedSuccess(stack, level.isClientSide()); }
    @Override public Component getName(ItemStack stack) { String name = stack.hasTag() ? stack.getTag().getString("CapturedName") : ""; return Component.literal(name.isEmpty() ? "Пустой терариум" : "Терариум: " + name); }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) { if (!stack.hasTag()) return; CompoundTag tag = stack.getTag(); if (tag.contains("CapturedName")) lines.add(Component.literal("Жилец: " + tag.getString("CapturedName"))); lines.add(Component.literal("Доверие: " + tag.getInt("Trust") + " | Декор: " + tag.getInt("DecorCount"))); }
}

package dev.sizecraft.item;
import dev.sizecraft.SizeCraft;
import dev.sizecraft.containment.ContainmentInteractions;
import dev.sizecraft.pet.BasePet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.UUID;
public class FilledJarItem extends Item {
    public FilledJarItem(Properties properties) { super(properties); }
    public static ItemStack create(ServerPlayer target) { ItemStack stack = new ItemStack(SizeCraft.FILLED_JAR); CompoundTag tag = stack.getOrCreateTag(); tag.putUUID("CapturedPlayer", target.getUUID()); tag.putString("CapturedName", target.getGameProfile().getName()); return stack; }
    public static String petName(BasePet pet) { return pet.getCustomName() != null ? pet.getCustomName().getString() : pet.getType().getDescription().getString(); }
    public static ItemStack createPet(BasePet pet) { ItemStack stack = new ItemStack(SizeCraft.FILLED_JAR); CompoundTag tag = stack.getOrCreateTag(), data = new CompoundTag(); ((dev.sizecraft.PersistentDataAccess) pet).sizecraft$getPersistentData().remove("SizeCraftTerrariumPetInside"); ((dev.sizecraft.PersistentDataAccess) pet).sizecraft$getPersistentData().remove("SizeCraftTerrariumRoom"); ((dev.sizecraft.PersistentDataAccess) pet).sizecraft$getPersistentData().remove("SizeCraftTerrariumOwner"); pet.save(data); tag.put("PetData", data); tag.putString("PetType", BuiltInRegistries.ENTITY_TYPE.getKey(pet.getType()).toString()); tag.putString("CapturedName", petName(pet)); return stack; }
    public static boolean containsFor(ServerPlayer holder, UUID target) { for (ItemStack stack : holder.getInventory().items) if (stack.is(SizeCraft.FILLED_JAR) && stack.hasTag() && target.equals(stack.getTag().getUUID("CapturedPlayer"))) return true; for (ItemStack stack : holder.getInventory().offhand) if (stack.is(SizeCraft.FILLED_JAR) && stack.hasTag() && target.equals(stack.getTag().getUUID("CapturedPlayer"))) return true; return false; }
    public static boolean consumeFor(ServerPlayer holder, UUID target) { for (int i = 0; i < holder.getInventory().items.size(); i++) { ItemStack stack = holder.getInventory().items.get(i); if (stack.is(SizeCraft.FILLED_JAR) && stack.hasTag() && target.equals(stack.getTag().getUUID("CapturedPlayer"))) { stack.shrink(1); giveEmpty(holder); return true; } } for (ItemStack stack : holder.getInventory().offhand) if (stack.is(SizeCraft.FILLED_JAR) && stack.hasTag() && target.equals(stack.getTag().getUUID("CapturedPlayer"))) { stack.shrink(1); giveEmpty(holder); return true; } return false; }
    private static void giveEmpty(ServerPlayer holder) { ItemStack empty = new ItemStack(SizeCraft.JAR); if (!holder.getInventory().add(empty)) holder.drop(empty, false); }
    @Override public Component getName(ItemStack stack) { String name = stack.hasTag() ? stack.getTag().getString("CapturedName") : "питомец"; return Component.literal("Терариум: " + name); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && stack.hasTag()) { CompoundTag tag = stack.getTag(); if (tag.contains("PetData")) { ResourceLocation typeId = ResourceLocation.tryParse(tag.getString("PetType")); java.util.Optional<net.minecraft.world.entity.EntityType<?>> entityType = typeId == null ? java.util.Optional.empty() : BuiltInRegistries.ENTITY_TYPE.getOptional(typeId); if (entityType.isEmpty()) return InteractionResultHolder.fail(stack); Entity entity = entityType.get().create(level); if (entity == null) return InteractionResultHolder.fail(stack); entity.load(tag.getCompound("PetData")); entity.setUUID(UUID.randomUUID()); entity.setPos(player.getX(), player.getY(), player.getZ()); level.addFreshEntity(entity); } else { UUID id = tag.getUUID("CapturedPlayer"); ServerPlayer target = player.getServer().getPlayerList().getPlayer(id); if (target == null) return InteractionResultHolder.fail(stack); if (ContainmentInteractions.escape(target)) return InteractionResultHolder.sidedSuccess(stack, level.isClientSide()); } stack.shrink(1); ItemStack empty = new ItemStack(SizeCraft.JAR); if (!player.getInventory().add(empty)) player.drop(empty, false); }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}

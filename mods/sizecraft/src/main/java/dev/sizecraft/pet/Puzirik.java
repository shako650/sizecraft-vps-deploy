package dev.sizecraft.pet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
public class Puzirik extends BasePet {
    public Puzirik(EntityType<Puzirik> type, Level level) { super(type, level); }
    @Override protected Item favoriteItem() { return Items.SLIME_BALL; }
    @Override public void playerTouch(Player player) { super.playerTouch(player); if (!level().isClientSide && mood() >= 20 && player instanceof ServerPlayer serverPlayer) { double power = serverPlayer.getBoundingBox().getYsize() < 0.5 ? 0.7 : 0.4; serverPlayer.setDeltaMovement(serverPlayer.getDeltaMovement().x, power, serverPlayer.getDeltaMovement().z); serverPlayer.hurtMarked = true; serverPlayer.fallDistance = 0; } }
}

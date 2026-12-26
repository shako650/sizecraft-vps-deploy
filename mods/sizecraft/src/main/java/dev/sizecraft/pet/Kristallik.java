package dev.sizecraft.pet;
import dev.sizecraft.ScaleAccess;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
public class Kristallik extends BasePet {
    public Kristallik(EntityType<Kristallik> type, Level level) { super(type, level); }
    @Override protected Item favoriteItem() { return Items.AMETHYST_SHARD; }
    @Override protected void abilityTick() { if (mood() < 20) return; long now = System.currentTimeMillis(); for (ServerPlayer player : level().getEntitiesOfClass(ServerPlayer.class, new AABB(blockPosition()).inflate(6))) { ScaleAccess access = (ScaleAccess) player; access.sizecraft$setNextChangeAt(Math.max(now, access.sizecraft$getNextChangeAt() - 1000L)); } if (level() instanceof net.minecraft.server.level.ServerLevel server) server.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.05, getZ(), 1, 0.03, 0.03, 0.03, 0); }
}

package dev.sizecraft.pet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
public class Lumik extends BasePet {
    public Lumik(EntityType<Lumik> type, Level level) { super(type, level); }
    @Override protected Item favoriteItem() { return Items.GLOW_BERRIES; }
    @Override protected void abilityTick() { if (mood() < 20) return; for (Player player : level().getEntitiesOfClass(Player.class, new AABB(blockPosition()).inflate(6))) player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false)); if (level() instanceof net.minecraft.server.level.ServerLevel server) server.sendParticles(ParticleTypes.GLOW, getX(), getY() + 0.05, getZ(), 2, 0.03, 0.03, 0.03, 0); }
}

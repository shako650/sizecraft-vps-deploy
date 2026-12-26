package dev.sizecraft.pet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
public class Mohnatik extends BasePet {
    public Mohnatik(EntityType<Mohnatik> type, Level level) { super(type, level); }
    @Override protected Item favoriteItem() { return Items.MOSS_BLOCK; }
    @Override protected void abilityTick() { if (mood() < 20) return; for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class, new AABB(blockPosition()).inflate(4), e -> e == this || e instanceof BasePet || e instanceof net.minecraft.world.entity.player.Player)) if (entity != this) entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0, false, false)); if (level() instanceof net.minecraft.server.level.ServerLevel server) server.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.04, getZ(), 2, 0.05, 0.02, 0.05, 0); }
}

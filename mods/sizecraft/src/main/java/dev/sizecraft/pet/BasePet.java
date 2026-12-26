package dev.sizecraft.pet;
import dev.sizecraft.ScaleAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
public abstract class BasePet extends TamableAnimal implements ScaleAccess {
    private float scale = 0.0625F; private int hunger = 100, mood = 100, trust = 0, rank; private boolean interactions = true, pvp; private long nextChange; private CompoundTag presets = new CompoundTag();
    protected BasePet(EntityType<? extends BasePet> type, Level level) { super(type, level); refreshDimensions(); }
    @Override protected void registerGoals() { goalSelector.addGoal(0, new FloatGoal(this)); goalSelector.addGoal(1, new PanicGoal(this, 1.2)); goalSelector.addGoal(2, new FollowOwnerGoal(this, 0.8, 2.0F, 12.0F, false)); goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.55)); goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 6.0F)); goalSelector.addGoal(5, new RandomLookAroundGoal(this)); }
    @Override public void tick() { super.tick(); if (!level().isClientSide && ((dev.sizecraft.PersistentDataAccess) this).sizecraft$getPersistentData().getBoolean("SizeCraftTerrariumPetInside")) dev.sizecraft.terrarium.TerrariumManager.enforcePet(this); if (!level().isClientSide && tickCount % 100 == 0) { if (hunger > 0) hunger--; if (hunger < 20 && mood > 0) mood -= 2; abilityTick(); } }
    protected abstract Item favoriteItem();
    protected void abilityTick() {}
    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) { if (level().isClientSide) return InteractionResult.SUCCESS; if (player.getItemInHand(hand).is(favoriteItem())) { if (!isTame()) { tame(player); setPersistenceRequired(); trust = 20; } else trust = Math.min(100, trust + 10); hunger = 100; mood = 100; if (!player.getAbilities().instabuild) player.getItemInHand(hand).shrink(1); player.displayClientMessage(Component.literal(getName().getString() + ": сытость 100, настроение 100, доверие " + trust), true); return InteractionResult.SUCCESS; } if (isOwnedBy(player)) { setOrderedToSit(!isOrderedToSit()); player.displayClientMessage(Component.literal(isOrderedToSit() ? "Питомец сидит" : "Питомец следует за тобой"), true); return InteractionResult.SUCCESS; } return InteractionResult.PASS; }
    @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putInt("PetHunger", hunger); tag.putInt("PetMood", mood); tag.putInt("PetTrust", trust); }
    @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); hunger = tag.getInt("PetHunger"); mood = tag.getInt("PetMood"); trust = tag.getInt("PetTrust"); scale = 0.0625F; refreshDimensions(); }
    public int hunger() { return hunger; } public static boolean checkPetSpawn(EntityType<? extends BasePet> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) { return true; } public int mood() { return mood; } public int trust() { return trust; }
    @Override public float sizecraft$getScale() { return scale; } @Override public void sizecraft$setScale(float value) { scale = 0.0625F; refreshDimensions(); } @Override public boolean sizecraft$areInteractionsEnabled() { return interactions; } @Override public void sizecraft$setInteractionsEnabled(boolean value) { interactions = value; } @Override public int sizecraft$getRank() { return rank; } @Override public void sizecraft$setRank(int value) { rank = value; } @Override public boolean sizecraft$isPvpEnabled() { return pvp; } @Override public void sizecraft$setPvpEnabled(boolean value) { pvp = value; } @Override public boolean sizecraft$isCaptureAllowed() { return true; } @Override public void sizecraft$setCaptureAllowed(boolean value) {} @Override public boolean sizecraft$isAutoClimbEnabled() { return false; } @Override public void sizecraft$setAutoClimbEnabled(boolean value) {} @Override public int sizecraft$getConsentMask() { return 0; } @Override public void sizecraft$setConsentMask(int mask) {} @Override public long sizecraft$getNextChangeAt() { return nextChange; } @Override public void sizecraft$setNextChangeAt(long value) { nextChange = value; } @Override public CompoundTag sizecraft$getPresets() { return presets; } @Override public void sizecraft$setPresets(CompoundTag value) { presets = value.copy(); } @Override public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) { return null; } @Override public boolean isFood(net.minecraft.world.item.ItemStack stack) { return false; }
}

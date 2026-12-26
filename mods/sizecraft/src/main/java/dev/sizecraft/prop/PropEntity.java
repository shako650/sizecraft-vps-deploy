package dev.sizecraft.prop;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
public class PropEntity extends Entity {
    private static final EntityDataAccessor<Float> PROP_SCALE_DATA = SynchedEntityData.defineId(PropEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> PROP_BLOCK_DATA = SynchedEntityData.defineId(PropEntity.class, EntityDataSerializers.INT);
    public PropEntity(EntityType<?> type, Level level) { super(type, level); }
    public void setup(Block block, float scale) { entityData.set(PROP_BLOCK_DATA, BuiltInRegistries.BLOCK.getId(block)); entityData.set(PROP_SCALE_DATA, scale); refreshDimensions(); }
    public Block getBlock() { return BuiltInRegistries.BLOCK.byId(entityData.get(PROP_BLOCK_DATA)); } public float getPropScale() { return entityData.get(PROP_SCALE_DATA); }
    @Override protected void defineSynchedData() { entityData.define(PROP_BLOCK_DATA, BuiltInRegistries.BLOCK.getId(Blocks.OAK_PLANKS)); entityData.define(PROP_SCALE_DATA, 1.0F); }
    @Override public EntityDimensions getDimensions(Pose pose) { return EntityDimensions.scalable(getPropScale(), getPropScale()); }
    @Override public void tick() { super.tick(); if (level().isClientSide) return; setDeltaMovement(0, 0, 0); refreshDimensions(); }
    @Override public Component getName() { return Component.literal("Пропс " + getPropScale() + "x"); }
    @Override public void addAdditionalSaveData(CompoundTag tag) { tag.putString("PropBlock", BuiltInRegistries.BLOCK.getKey(getBlock()).toString()); tag.putFloat("PropScale", getPropScale()); }
    @Override public void readAdditionalSaveData(CompoundTag tag) { Block saved = tag.contains("PropBlock") ? BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse(tag.getString("PropBlock"))) : Blocks.OAK_PLANKS; float scale = tag.contains("PropScale") ? tag.getFloat("PropScale") : 1.0F; setup(saved, scale); }
}

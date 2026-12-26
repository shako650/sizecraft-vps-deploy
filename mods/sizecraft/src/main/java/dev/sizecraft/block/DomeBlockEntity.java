package dev.sizecraft.block;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public class DomeBlockEntity extends BlockEntity {
    private int radius;
    public DomeBlockEntity(BlockPos pos, BlockState state) { super(dev.sizecraft.SizeCraft.DOME_BLOCK_ENTITY, pos, state); }
    public int getRadius() { return radius; }
    public void setRadius(int radius) { this.radius = radius; setChanged(); }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); tag.putInt("DomeRadius", radius); }
    @Override public void load(CompoundTag tag) { super.load(tag); radius = tag.getInt("DomeRadius"); }
}

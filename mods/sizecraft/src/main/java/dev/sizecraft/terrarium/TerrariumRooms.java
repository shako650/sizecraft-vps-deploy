package dev.sizecraft.terrarium;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
public class TerrariumRooms extends SavedData {
    private int nextX = 0;
    public static TerrariumRooms load(CompoundTag tag) { TerrariumRooms rooms = new TerrariumRooms(); rooms.nextX = tag.getInt("NextRoomX"); return rooms; }
    @Override public CompoundTag save(CompoundTag tag) { tag.putInt("NextRoomX", nextX); return tag; }
    public BlockPos allocate() { BlockPos pos = new BlockPos(nextX, 200, 0); nextX += 32; setDirty(); return pos; }
}

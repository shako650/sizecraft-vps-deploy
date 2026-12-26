package dev.sizecraft.block;
import dev.sizecraft.SizeCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
public class DomeBlock extends BaseEntityBlock {
    public DomeBlock(Properties properties) { super(properties); }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new DomeBlockEntity(pos, state); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof DomeBlockEntity dome)) return InteractionResult.FAIL;
        if (player.isShiftKeyDown()) { if (dome.getRadius() == 0) { player.displayClientMessage(Component.literal("Этот проектор ещё не создавал купол"), true); return InteractionResult.FAIL; } int removed = clearDome(level, pos, dome.getRadius()); dome.setRadius(0); player.displayClientMessage(Component.literal("Купол убран: " + removed + " блоков"), true); return InteractionResult.SUCCESS; }
        int radius = radiusFor(SizeCraft.getScale(player));
        if (pos.getY() + radius + 2 >= level.getMaxBuildHeight()) { player.displayClientMessage(Component.literal("Недостаточно высоты для купола радиусом " + radius), true); return InteractionResult.FAIL; }
        if (dome.getRadius() > 0) clearDome(level, pos, dome.getRadius());
        int placed = buildDome(level, pos, radius, SizeCraft.getScale(player)); dome.setRadius(radius);
        player.displayClientMessage(Component.literal("Купол готов: радиус " + radius + ", блоков " + placed + ". Shift + ПКМ — убрать"), true); return InteractionResult.SUCCESS;
    }
    public static int radiusFor(float scale) { return Mth.clamp(Mth.ceil(2.5F * scale + 1.0F), 2, 48); }
    private static int buildDome(Level level, BlockPos center, int radius, float scale) {
        int placed = 0; int doorHalfWidth = Mth.clamp(Mth.ceil(scale * 0.4F), 1, 8); int doorHeight = Mth.clamp(Mth.ceil(2.2F * scale), 2, Math.max(2, radius - 1));
        double outer = (radius + 0.35) * (radius + 0.35), inner = (radius - 0.85) * (radius - 0.85);
        for (int dx = -radius; dx <= radius; dx++) for (int dy = 0; dy <= radius; dy++) for (int dz = -radius; dz <= radius; dz++) { double distance = dx * dx + dy * dy + dz * dz; if (distance < inner || distance > outer) continue; if (dz > 0 && Math.abs(dx) <= doorHalfWidth && dy < doorHeight) continue; BlockPos target = center.offset(dx, dy, dz); if (target.equals(center) || !level.getBlockState(target).canBeReplaced()) continue; level.setBlock(target, SizeCraft.DOME_SHELL.defaultBlockState(), 3); placed++; }
        return placed;
    }
    private static int clearDome(Level level, BlockPos center, int radius) {
        int removed = 0;
        for (int dx = -radius; dx <= radius; dx++) for (int dy = 0; dy <= radius; dy++) for (int dz = -radius; dz <= radius; dz++) { BlockPos target = center.offset(dx, dy, dz); if (level.getBlockState(target).is(SizeCraft.DOME_SHELL)) { level.removeBlock(target, false); removed++; } }
        return removed;
    }
}

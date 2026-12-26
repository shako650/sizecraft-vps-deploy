package dev.sizecraft.prop;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import java.util.List;
import java.util.UUID;
public final class PropManager {
    public static final List<Block> MATERIALS = List.of(Blocks.OAK_PLANKS, Blocks.STONE_BRICKS, Blocks.GLASS, Blocks.GOLD_BLOCK, Blocks.AMETHYST_BLOCK, Blocks.GLOWSTONE);
    public static final String[] NAMES = {"Дуб", "Кирпич", "Стекло", "Золото", "Аметист", "Свет"};
    public static final float[] SCALES = {0.25F, 0.5F, 1.0F, 2.0F, 4.0F, 8.0F, 16.0F};
    private PropManager() {}
    public static UUID spawn(Level level, Block block, float scale, BlockPos pos) { PropEntity prop = new PropEntity(dev.sizecraft.SizeCraft.PROP_ENTITY, level); prop.setup(block, scale); prop.setPos(pos.getX(), pos.getY(), pos.getZ()); prop.addTag("sizecraft_prop"); level.addFreshEntity(prop); return prop.getUUID(); }
    public static int clearNear(Level level, BlockPos center, double radius) { int count = 0; for (net.minecraft.world.entity.Entity entity : level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new net.minecraft.world.phys.AABB(center).inflate(radius))) if (entity.getTags().contains("sizecraft_prop")) { entity.discard(); count++; } return count; }
    public static String describe(ItemStack stack) { int material = stack.hasTag() ? stack.getTag().getInt("PropMaterial") % MATERIALS.size() : 0; int scale = stack.hasTag() ? stack.getTag().getInt("PropScaleIndex") % SCALES.length : 1; return NAMES[material] + " x" + SCALES[scale]; }
}

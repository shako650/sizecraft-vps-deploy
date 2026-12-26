package dev.sizecraft;

import dev.sizecraft.block.DomeBlock;
import dev.sizecraft.block.DomeBlockEntity;
import dev.sizecraft.containment.ContainmentInteractions;
import dev.sizecraft.item.*;
import dev.sizecraft.terrarium.TerrariumManager;
import dev.sizecraft.prop.PropWandItem;
import dev.sizecraft.prop.PropEntity;
import dev.sizecraft.pet.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biomes;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public class SizeCraft implements ModInitializer {
    public static final String MOD_ID = "sizecraft";
    public static final String VERSION = "1.8.5";
    public static float MIN_SCALE = 0.03125F;
    public static float MAX_SCALE = 16.0F;
    public static final ResourceLocation SCALE_PACKET = new ResourceLocation(MOD_ID, "scale");
    public static final ResourceLocation ACTION_PACKET = new ResourceLocation(MOD_ID, "action");
    public static final ResourceLocation SIZE_KEY_PACKET = new ResourceLocation(MOD_ID, "size_key");
    public static final ResourceLocation POCKET_PACKET = new ResourceLocation(MOD_ID, "pocket");
    public static final ResourceLocation CARE_PACKET = new ResourceLocation(MOD_ID, "care");
    public static final ResourceLocation CARE_INFO_PACKET = new ResourceLocation(MOD_ID, "care_info");
    public static final ResourceLocation OPEN_CARE_PACKET = new ResourceLocation(MOD_ID, "open_care");
    public static final ResourceLocation QUICK_MENU_PACKET = new ResourceLocation(MOD_ID, "quick_menu");
    public static final ResourceLocation OPEN_QUICK_MENU_PACKET = new ResourceLocation(MOD_ID, "open_quick_menu");
    public static final ResourceLocation CONSENT_PACKET = new ResourceLocation(MOD_ID, "consent");
    public static final ResourceLocation CONSENT_INFO_PACKET = new ResourceLocation(MOD_ID, "consent_info");
    public static final ResourceLocation OPEN_CONSENT_PACKET = new ResourceLocation(MOD_ID, "open_consent");
    public static final ResourceLocation SESSION_PACKET = new ResourceLocation(MOD_ID, "session");
    public static final ResourceLocation SESSION_STATUS_PACKET = new ResourceLocation(MOD_ID, "session_status");
    public static final ResourceLocation OPEN_SESSION_PACKET = new ResourceLocation(MOD_ID, "open_session");
    public static final ResourceLocation CLIMB_PACKET = new ResourceLocation(MOD_ID, "climb_packet");
    public static final ResourceLocation SESSION_TARGET_PACKET = new ResourceLocation(MOD_ID, "session_target");
    public static final Item SHRINKER = register("shrinker", new SizeItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), SizeItem.Mode.SHRINK));
    public static final Item GROWER = register("grower", new SizeItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), SizeItem.Mode.GROW));
    public static final Item SIZE_RESETTER = register("size_resetter", new SizeItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), SizeItem.Mode.RESET));
    public static final Item JAR = register("jar", new JarItem(new Item.Properties().stacksTo(16)));
    public static final Item FILLED_JAR = register("filled_jar", new FilledJarItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item ROPE = register("rope", new RopeItem(new Item.Properties().stacksTo(1).durability(20)));
    public static final Item TERRARIUM = register("terrarium", new TerrariumItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final Item TERRARIUM_UPGRADE = register("terrarium_upgrade", new TerrariumUpgradeItem(new Item.Properties().stacksTo(4).rarity(Rarity.UNCOMMON)));
    public static final Item CARE_REMOTE = register("care_remote", new CareRemoteItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final Item PROP_WAND = register("prop_wand", new PropWandItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final Item SIZE_CONTROLLER = register("size_controller", new SizeControllerItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final EntityType<PropEntity> PROP_ENTITY = registerPropEntity("prop_entity");
    public static final EntityType<Lumik> LUMIK_ENTITY = registerEntity("lumik", FabricEntityTypeBuilder.create(MobCategory.CREATURE, Lumik::new).dimensions(EntityDimensions.fixed(0.8F, 0.8F)));
    public static final EntityType<Mohnatik> MOHNATIK_ENTITY = registerEntity("mohnatik", FabricEntityTypeBuilder.create(MobCategory.CREATURE, Mohnatik::new).dimensions(EntityDimensions.fixed(0.8F, 0.8F)));
    public static final EntityType<Puzirik> PUZIRIK_ENTITY = registerEntity("puzirik", FabricEntityTypeBuilder.create(MobCategory.CREATURE, Puzirik::new).dimensions(EntityDimensions.fixed(0.8F, 0.8F)));
    public static final EntityType<Kristallik> KRISTALLIK_ENTITY = registerEntity("kristallik", FabricEntityTypeBuilder.create(MobCategory.CREATURE, Kristallik::new).dimensions(EntityDimensions.fixed(0.8F, 0.8F)));
    public static final Item LUMIK_EGG = register("lumik_spawn_egg", new SpawnEggItem(LUMIK_ENTITY, 0x9BEAFF, 0xFFF27A, new Item.Properties()));
    public static final Item MOHNATIK_EGG = register("mohnatik_spawn_egg", new SpawnEggItem(MOHNATIK_ENTITY, 0x6FA65A, 0xC4E6A0, new Item.Properties()));
    public static final Item PUZIRIK_EGG = register("puzirik_spawn_egg", new SpawnEggItem(PUZIRIK_ENTITY, 0x82D9E8, 0xE3FFFF, new Item.Properties()));
    public static final Item KRISTALLIK_EGG = register("kristallik_spawn_egg", new SpawnEggItem(KRISTALLIK_ENTITY, 0x9A6FE8, 0xD5B5FF, new Item.Properties()));
    private static <T extends BasePet> EntityType<T> registerEntity(String name, FabricEntityTypeBuilder<T> builder) { return Registry.register(BuiltInRegistries.ENTITY_TYPE, new ResourceLocation(MOD_ID, name), builder.build()); }
    public static final Block DOME_PROJECTOR = registerBlock("dome_projector", new DomeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.0F).sound(SoundType.AMETHYST).lightLevel(state -> 12)));
    public static final Block DOME_SHELL = registerBlock("dome_shell", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.3F).sound(SoundType.GLASS).noOcclusion().isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)));
    public static final Item DOME_PROJECTOR_ITEM = register("dome_projector", new BlockItem(DOME_PROJECTOR, new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final Item DOME_SHELL_ITEM = register("dome_shell", new BlockItem(DOME_SHELL, new Item.Properties()));
    public static final BlockEntityType<DomeBlockEntity> DOME_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, new ResourceLocation(MOD_ID, "dome_projector"), FabricBlockEntityTypeBuilder.create(DomeBlockEntity::new, DOME_PROJECTOR).build(null));
    private static EntityType<PropEntity> registerPropEntity(String name) { net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder<PropEntity> builder = net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder.create(MobCategory.MISC, PropEntity::new).dimensions(net.minecraft.world.entity.EntityDimensions.fixed(1.0F, 1.0F)); return Registry.register(BuiltInRegistries.ENTITY_TYPE, new ResourceLocation(MOD_ID, name), builder.build()); }
    private static Block registerBlock(String name, Block block) { return Registry.register(BuiltInRegistries.BLOCK, new ResourceLocation(MOD_ID, name), block); }
    private static Item register(String name, Item item) { return Registry.register(BuiltInRegistries.ITEM, new ResourceLocation(MOD_ID, name), item); }
    @Override public void onInitialize() {
        dev.sizecraft.config.ConfigManager.load(); MIN_SCALE = dev.sizecraft.config.ConfigManager.get().minScale; MAX_SCALE = dev.sizecraft.config.ConfigManager.get().maxScale;
        org.slf4j.LoggerFactory.getLogger("SizeCraft").info("SizeCraft RP version {}", VERSION);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> { entries.accept(SHRINKER); entries.accept(GROWER); entries.accept(SIZE_RESETTER); entries.accept(JAR); entries.accept(ROPE); entries.accept(TERRARIUM); entries.accept(TERRARIUM_UPGRADE); entries.accept(CARE_REMOTE); entries.accept(PROP_WAND); entries.accept(SIZE_CONTROLLER); });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> entries.accept(DOME_PROJECTOR_ITEM));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS).register(entries -> entries.accept(DOME_SHELL_ITEM));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> { entries.accept(LUMIK_EGG); entries.accept(MOHNATIK_EGG); entries.accept(PUZIRIK_EGG); entries.accept(KRISTALLIK_EGG); });
        FabricDefaultAttributeRegistry.register(LUMIK_ENTITY, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4.0).add(Attributes.MOVEMENT_SPEED, 0.25));
        FabricDefaultAttributeRegistry.register(MOHNATIK_ENTITY, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.2));
        FabricDefaultAttributeRegistry.register(PUZIRIK_ENTITY, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 5.0).add(Attributes.MOVEMENT_SPEED, 0.22));
        FabricDefaultAttributeRegistry.register(KRISTALLIK_ENTITY, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 8.0).add(Attributes.MOVEMENT_SPEED, 0.16));
        SpawnPlacements.register(LUMIK_ENTITY, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BasePet::checkPetSpawn);
        SpawnPlacements.register(MOHNATIK_ENTITY, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BasePet::checkPetSpawn);
        SpawnPlacements.register(PUZIRIK_ENTITY, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BasePet::checkPetSpawn);
        SpawnPlacements.register(KRISTALLIK_ENTITY, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BasePet::checkPetSpawn);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.FOREST, Biomes.FLOWER_FOREST), MobCategory.CREATURE, LUMIK_ENTITY, 2, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.LUSH_CAVES), MobCategory.CREATURE, MOHNATIK_ENTITY, 2, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.SWAMP), MobCategory.CREATURE, PUZIRIK_ENTITY, 2, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.DRIPSTONE_CAVES), MobCategory.CREATURE, KRISTALLIK_ENTITY, 1, 1, 1);
        PlayerInteractions.register(); PlayerAbilities.register(); ContainmentInteractions.register(); TerrariumManager.register(); SizeRanks.register(); SizeCommands.register(); QuickMenuManager.register(); ConsentManager.register(); SessionManager.register(); ClimbManager.register();
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> syncAll(server, null));
        ServerTickEvents.END_SERVER_TICK.register(server -> { if (server.getTickCount() % 20 == 0) syncAll(server, null); });
    }
    public static float getScale(Entity entity) { return entity instanceof ScaleAccess access ? access.sizecraft$getScale() : 1.0F; }
    public static float setScale(Entity entity, float scale) { float applied = Mth.clamp(scale, MIN_SCALE, MAX_SCALE); if (entity instanceof ScaleAccess access) access.sizecraft$setScale(applied); return applied; }
    public static void syncAll(MinecraftServer server, Entity changed) {
        if (server == null) return;
        for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
            if (changed != null) sendScale(viewer, changed); else for (ServerPlayer target : server.getPlayerList().getPlayers()) sendScale(viewer, target);
        }
    }
    private static void sendScale(ServerPlayer viewer, Entity target) { FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer()); buf.writeInt(target.getId()); buf.writeFloat(getScale(target)); ServerPlayNetworking.send(viewer, SCALE_PACKET, buf); }
}

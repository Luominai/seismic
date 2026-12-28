package luominai.seismic.blocks;

import luominai.seismic.Seismic;
import luominai.seismic.blocks.custom.CalibratedSculkShriekerBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class SeismicBlockEntities {

    public static void registerSeismicBlockEntities() {
        Seismic.LOGGER.info("Registering Seismic Block Entities for " + Seismic.MOD_ID);
    }

    // register block entities
    public static final BlockEntityType<CalibratedSculkShriekerBlockEntity> CALIBRATED_SCULK_SHRIEKER_BLOCK_ENTITY = register(
            "calibrated_sculk_shrieker",
            CalibratedSculkShriekerBlockEntity::new,
            SeismicBlocks.CALIBRATED_SCULK_SHRIEKER
    );
    private static <T extends BlockEntity> BlockEntityType<T> register(
            String name,
            FabricBlockEntityTypeBuilder.Factory<? extends T> entityFactory,
            Block... blocks
    ) {
        Identifier id = Seismic.id(name);
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id, FabricBlockEntityTypeBuilder.<T>create(entityFactory, blocks).build());
    }
}

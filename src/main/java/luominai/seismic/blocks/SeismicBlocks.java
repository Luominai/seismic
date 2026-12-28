package luominai.seismic.blocks;

import luominai.seismic.Seismic;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.List;
import java.util.function.Function;

public class SeismicBlocks {

    public static void registerSeismicBlocks() {
        Seismic.LOGGER.info("Registering Seismic Blocks for " + Seismic.MOD_ID);
    }

    // register functions
    private static Block register(ResourceKey<Block> id, Function<BlockBehaviour.Properties, Block> blockFactory, BlockBehaviour.Properties properties) {
        // Create the block instance
        Block block = blockFactory.apply(properties.setId(id));

        return Registry.register(BuiltInRegistries.BLOCK, id, block);
    }
    private static Block register(BlockItemId id, Function<BlockBehaviour.Properties, Block> blockFactory, BlockBehaviour.Properties properties) {
        // Create the block instance
        Block block = register(id.block(), blockFactory, properties);

        // Create the block item instance
        BlockItem blockItem = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(id.item()));
        Registry.register(BuiltInRegistries.ITEM, id.item(), blockItem);

        return block;
    }

    // adding blocks
    public static final Block CALIBRATED_SCULK_SHRIEKER = register(
            SeismicBlockItemIds.CALIBRATED_SCULK_SHRIEKER,
            Block::new,
            BlockBehaviour.Properties.of().sound(BlockSoundSets.SCULK_SHRIEKER)
    );


    // creating custom creative mode tab
    public static final ResourceKey<CreativeModeTab> SEISMIC_TAB_KEY = ResourceKey.create(
            BuiltInRegistries.CREATIVE_MODE_TAB.key(), Seismic.id("creative_tab")
    );
    public static final CreativeModeTab SEISMIC_TAB = FabricCreativeModeTab.builder()
            .icon(() -> new ItemStack(Items.SCULK_SHRIEKER))
            .title(Component.translatable("creativeTab.seismic"))
            .displayItems((params, output) -> {
                // The tab builder also accepts Blocks
                output.accept(SeismicBlocks.CALIBRATED_SCULK_SHRIEKER);
            })
            .build();
}

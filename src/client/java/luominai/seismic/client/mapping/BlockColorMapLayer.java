package luominai.seismic.client.mapping;

import luominai.seismic.client.SeismicClient;
import luominai.seismic.storage.ChunkScan;
import luominai.seismic.storage.Floor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class BlockColorMapLayer extends MapLayer{
    public static int seaLevel = 63;

    @Override
    public int getColor(int x, int z, ChunkScan scan, int cameraY) {
        Floor floor = scan.getFloor(x, cameraY, z);
        if (floor == null) {
            return ARGB.white(255);
        }
        if (floor.block == Blocks.GRASS_BLOCK.defaultBlockState()) {
            if (floor.biome.value().coldEnoughToSnow(
                    new BlockPos(scan.pos.getBlockX(x), floor.height, scan.pos.getBlockZ(z)),
                    seaLevel
            )) {
                return ARGB.color(255, Blocks.SNOW.defaultMapColor().col);
            }
            return ARGB.color(255, floor.biome.value().getGrassColor(x, z));
        }
        if (floor.block == Blocks.WATER.defaultBlockState()) {
            if (floor.biome.value().coldEnoughToSnow(
                    new BlockPos(scan.pos.getBlockX(x), floor.height, scan.pos.getBlockZ(z)),
                    seaLevel
            )) {
                return ARGB.color(255, Blocks.ICE.defaultMapColor().col);
            }
            return ARGB.color(255, floor.biome.value().getWaterColor());
        }
        return ARGB.color(255, floor.block.getBlock().defaultMapColor().col);
    }
}

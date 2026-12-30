package luominai.seismic.client.mapping;

import com.mojang.blaze3d.platform.NativeImage;
import luominai.seismic.storage.ChunkScan;
import luominai.seismic.storage.Floor;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class FluidColorMapLayer extends MapLayer {

    @Override
    public int getColor(int x, int z, ChunkScan scan, int cameraY) {
        Floor floor = scan.getFloor(x, cameraY, z);
        if (floor == null) {
            return ARGB.white(255);
        }
        if (floor.block == Blocks.WATER.defaultBlockState()) {
            return ARGB.color(255, Blocks.WATER.defaultMapColor().col);
        }
        if (floor.block == Blocks.LAVA.defaultBlockState()) {
            return ARGB.color(255, Blocks.LAVA.defaultMapColor().col);
        }
        return ARGB.white(255);
    }
}

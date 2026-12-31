package luominai.seismic.client.mapping;

import com.mojang.blaze3d.platform.NativeImage;
import luominai.seismic.storage.ChunkScan;
import luominai.seismic.storage.Floor;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class TerrainHeightMapLayer extends MapLayer {
    int minValue = 32;
    int maxValue = 223;
    int blocksPerBand = 16;

    @Override
    public int getColor(int x, int z, ChunkScan scan, int cameraY) {
        Floor floor = scan.getFloor(x, cameraY, z);
        if (floor == null) { return ARGB.color(0, 0,0 ,0); }
        int band = (floor.height - scan.minY) / blocksPerBand + 16;
        int numColors = (scan.maxY - scan.minY) / blocksPerBand;
        int value = minValue + ((maxValue - minValue) / numColors * band);
        return ARGB.color(255, value, value, value);
    }
}

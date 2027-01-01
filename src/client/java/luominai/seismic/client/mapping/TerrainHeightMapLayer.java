package luominai.seismic.client.mapping;

import luominai.seismic.storage.ChunkScan;
import luominai.seismic.storage.Floor;
import net.minecraft.util.ARGB;

public class TerrainHeightMapLayer extends MapLayer {
    int minValue = 0;
    int maxValue = 255;
    int blocksPerBand = 8;

    @Override
    public int getColor(int x, int z, ChunkScan scan, int cameraY) {
        Floor floor = scan.getDiscoveredFloor(x, cameraY, z);
        if (floor == null) { return ARGB.color(0, 0,0 ,0); }
        int band = (floor.height - scan.minY) / blocksPerBand + 24;
        band = Math.min(band, (scan.maxY - scan.minY) / blocksPerBand);
        int numBands = (scan.maxY - scan.minY) / blocksPerBand;
        int value = (int) (minValue + ((maxValue - minValue) * ((double) band / numBands)));
        return ARGB.color(255, value, value, value);
    }
}

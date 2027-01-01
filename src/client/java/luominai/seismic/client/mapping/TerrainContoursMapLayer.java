package luominai.seismic.client.mapping;

import luominai.seismic.storage.ChunkScan;
import luominai.seismic.storage.Floor;
import net.minecraft.util.ARGB;

public class TerrainContoursMapLayer extends MapLayer {
    int majorContourColor = ARGB.color(255, 64, 64, 64);
    int minorContourColor = ARGB.color(255, 160, 160, 160);
    int blocksPerBand = 8;
    public static int[][] neighbors = { {0, -1}, {1, 0}, {0, 1}, {-1, 0} };

    @Override
    public int getColor(int x, int z, ChunkScan scan, int cameraY) {
        Floor floor = scan.getDiscoveredFloor(x, cameraY, z);
        for (int[] offset : neighbors) {
            int dx = offset[0], dz = offset[1];
            if (!outOfBounds(x + dx, z + dz)) {
                Floor neighbor = scan.getFloor(x + dx, cameraY, z + dz);
                if (shouldHaveBorder(floor, neighbor, scan)) {
                    if (shouldUseMajorBorder(floor, neighbor, scan)) {
                        return majorContourColor;
                    }
                    return minorContourColor;
                }
            }
        }
        return ARGB.white(255);
    }

    public boolean outOfBounds(int x, int z) { return x < 0 || x > 15 || z < 0 || z > 15; }
    public boolean shouldHaveBorder(Floor center, Floor neighbor, ChunkScan scan) {
        if (neighbor == null) { return false; }
        if (center == null) { return false; }
        boolean bandChanged = (center.height - scan.minY) / blocksPerBand != (neighbor.height - scan.minY) / blocksPerBand;
        boolean solidityChanged = (center.block.getFluidState() != neighbor.block.getFluidState());
        return bandChanged || solidityChanged;
    }
    public boolean shouldUseMajorBorder(Floor center, Floor neighbor, ChunkScan scan) {
        int band = (center.height - scan.minY) / blocksPerBand;
        boolean neighborIsHigher = center.height < neighbor.height;
        return Math.floorMod(band, 3) == 1 && neighborIsHigher;
    }
}

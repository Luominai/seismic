package luominai.seismic.client.mapping;

import luominai.seismic.storage.ChunkScan;
import luominai.seismic.storage.Floor;
import net.minecraft.util.ARGB;

public class CarverExclusionMapLayer extends MapLayer{
    @Override
    public int getColor(int x, int z, ChunkScan scan, int cameraY) {
        int floorIndex = scan.getFloorIndex(x, cameraY, z);
        if (floorIndex == -1) {
            return ARGB.white(255);
        }
        Floor floor = scan.getColumn(x, z).get(floorIndex);
        if (floor.isCarved && floorIndex != 0) {
            return ARGB.color(0, 0, 0, 0);
        }
        return ARGB.white(255);
    }
}

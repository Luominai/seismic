package luominai.seismic.client.mapping;

import com.mojang.blaze3d.platform.NativeImage;
import luominai.seismic.storage.ChunkScan;
import net.minecraft.util.ARGB;

/**
 * MapLayers take a ChunkScan and return a 16x16 texture based on the information in the ChunkScan
 * MapScreen may stack multiple MapLayers to achieve a look
 * Infrastructure taken from BlazeMaps
 */
public abstract class MapLayer {

    public MapLayer() {}
    public interface PixelConsumer { int accept(int x, int z, ChunkScan scan); }
    public abstract int getColor(int x, int z, ChunkScan scan, int cameraY);
    public void apply(NativeImage pixels, ChunkScan scan, int cameraY) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int color = pixels.getPixel(x, z);
                int tint = getColor(x, z, scan, cameraY);
                pixels.setPixel(x, z, ARGB.multiply(color, tint));
            }
        }
    }
}

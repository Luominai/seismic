package luominai.seismic.client.mapping;

import com.mojang.blaze3d.platform.NativeImage;
import luominai.seismic.storage.ChunkScan;
import net.minecraft.util.ARGB;

import java.util.List;

public class MapRenderer {
    List<MapLayer> mapLayers;

    public MapRenderer(List<MapLayer> mapLayers) {
        this.mapLayers = mapLayers;
    }

    public NativeImage getTexture(ChunkScan scan, int cameraY) {
        NativeImage pixels = getBlank();
        mapLayers.forEach(mapLayer -> {
            mapLayer.apply(pixels, scan, cameraY);
        });
        return pixels;
    }

    public static NativeImage getBlank() {
        NativeImage pixels = new NativeImage(16, 16, true);
        pixels.fillRect(0, 0, 16,16, ARGB.color(255,255,255,255));
        return pixels;
    }
}

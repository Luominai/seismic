package luominai.seismic.client.storage;

import luominai.seismic.storage.Landmark;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.Function;

public class MapStorage extends HashMap<ChunkPos, MapRegion> {
    public List<Landmark> landmarks = new ArrayList<>();

    public boolean containsPos(int blockX, int blockZ) {
        ChunkPos regionPos = new ChunkPos(blockX >> 9, blockZ >> 9);
        ChunkPos chunkPos = new ChunkPos(blockX >> 4, blockZ >> 4);
        return this.containsKey(regionPos) &&
                this.get(regionPos).containsKey(chunkPos);
    }

    public boolean containsChunkPos(int chunkX, int chunkZ) {
        return containsPos(chunkX << 4, chunkZ << 4);
    }

    public MapChunk getChunkAtBlock(int blockX, int blockZ) {
        ChunkPos regionPos = new ChunkPos(blockX >> 9, blockZ >> 9);
        ChunkPos chunkPos = new ChunkPos(blockX >> 4, blockZ >> 4);
        return this.get(regionPos).get(chunkPos);
    }

    public int getHeightAtBlock(int blockX, int blockZ) {
        return getHeightAtBlock(blockX, blockZ, Integer.MAX_VALUE);
    }

    public int getHeightAtBlock(int blockX, int blockZ, int ceil) {
        MapChunk chunk = getChunkAtBlock(blockX, blockZ);
        return chunk.scan.getHeightAtColumn(Math.floorMod(blockX, 16), Math.floorMod(blockZ, 16), ceil);
    }
}

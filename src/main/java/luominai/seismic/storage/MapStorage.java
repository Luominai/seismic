package luominai.seismic.storage;

import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class MapStorage {
    public HashMap<ChunkPos, MapRegion> regions = new HashMap<>();
    public List<Landmark> landmarks = new ArrayList<>();

    public boolean containsPos(int blockX, int blockZ) {
        ChunkPos regionPos = new ChunkPos(blockX >> 9, blockZ >> 9);
        ChunkPos chunkPos = new ChunkPos(blockX >> 4, blockZ >> 4);
        return regions.containsKey(regionPos) &&
                regions.get(regionPos).chunks.containsKey(chunkPos);
    }

    public boolean containsChunkPos(int chunkX, int chunkZ) {
        return containsPos(chunkX << 4, chunkZ << 4);
    }

    public MapChunk getChunkAtBlock(int blockX, int blockZ) {
        ChunkPos regionPos = new ChunkPos(blockX >> 9, blockZ >> 9);
        ChunkPos chunkPos = new ChunkPos(blockX >> 4, blockZ >> 4);
        return regions.get(regionPos).chunks.get(chunkPos);
    }

    public int getHeightAtBlock(int blockX, int blockZ) {
        return getHeightAtBlock(blockX, blockZ, Integer.MAX_VALUE);
    }

    public int getHeightAtBlock(int blockX, int blockZ, int ceil) {
        MapChunk chunk = getChunkAtBlock(blockX, blockZ);
        return chunk.scan.getHeightAtColumn(blockX, blockZ, ceil);
    }
}

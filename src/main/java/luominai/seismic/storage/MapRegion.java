package luominai.seismic.storage;

import net.minecraft.world.level.ChunkPos;

import java.util.HashMap;

public class MapRegion {
    public HashMap<ChunkPos, MapChunk> chunks = new HashMap<>();
}

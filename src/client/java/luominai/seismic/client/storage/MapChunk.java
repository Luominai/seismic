package luominai.seismic.client.storage;
import luominai.seismic.storage.ChunkScan;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;

public class MapChunk {
    public ChunkScan scan = null;
    public Identifier texture = null;
    public boolean isDirty = false;
    public boolean isDrawn = false;
    public ChunkPos pos;

    public MapChunk(ChunkPos pos) {
        this.pos = pos;
    }
}

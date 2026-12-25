package luominai.seismic.storage;

import net.minecraft.resources.Identifier;

public class MapChunk {
    public ChunkScan scan = null;
    public Identifier texture = null;
    public boolean isDirty = false;
    public boolean isDrawn = false;
}

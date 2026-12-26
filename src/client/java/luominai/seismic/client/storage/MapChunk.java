package luominai.seismic.client.storage;
import luominai.seismic.storage.ChunkScan;
import net.minecraft.nbt.CompoundTag;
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

    public static CompoundTag toNbt(MapChunk chunk) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", chunk.pos.x());
        tag.putInt("z", chunk.pos.z());
        tag.put("scan", ChunkScan.toNbt(chunk.scan));
        return tag;
    }
    public static MapChunk fromNbt(CompoundTag tag) {
        MapChunk chunk = new MapChunk(new ChunkPos(
                tag.getIntOr("x", 0),
                tag.getIntOr("z", 0)
        ));
        chunk.scan = ChunkScan.fromNbt(tag.getCompoundOrEmpty("scan"));
        return chunk;
    }
}

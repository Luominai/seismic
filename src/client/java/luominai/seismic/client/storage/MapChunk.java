package luominai.seismic.client.storage;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import luominai.seismic.storage.ChunkScan;
import luominai.seismic.storage.Floor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;

import java.util.BitSet;
import java.util.List;

public class MapChunk {
    public ChunkScan scan = null;
    public NativeImage pixels = new NativeImage(16, 16, true);
    public boolean isDirty = false;
    public boolean isDrawn = false;
    public ChunkPos pos;
    public int highestY = Integer.MIN_VALUE;
    public BitSet signature;
    public int upper;
    public int lower;
    public boolean isBaking = false;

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

    public static void uploadImage(MapChunk chunk, GpuTexture atlus) {
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(
                atlus, chunk.pixels.getPixelBytes(),
                0, 0,
                chunk.scan.pos.getRegionLocalX() << 4, chunk.scan.pos.getRegionLocalZ() << 4,
                16, 16
        );
        chunk.isDirty = false;
        chunk.isDrawn = true;
    }

    // signature corresponding to the height. can be used to determine if this chunk needs to be rebaked
    public static BitSet calculateSignature(MapChunk chunk, int height) {
        // each floor index can be a short. 256 shorts. each long is 4 shorts. 64 longs.
        long[] floorIndexes = new long[64];
        for (int x = 0; x < 16; x++) {
            for (int z1 = 0; z1 < 4; z1++) {
                long packedIndexes = 0;
                for (int z2 = 0; z2 < 4; z2++) {
                    // convert the floor index to a short
                    short floorIndex = (short) chunk.scan.getFloorIndex(x, height, (z1 << 2) + z2);
                    // convert the short to an unsigned long (extended with 0s)
                    long unsigned = Short.toUnsignedLong(floorIndex);
                    // pack this unsigned long into packedIndexes, shifting left by z2 short values
                    packedIndexes = packedIndexes | (unsigned << (z2 * 16));
                }
                floorIndexes[(x << 2) + z1] = packedIndexes;
            }
        }
        return BitSet.valueOf(floorIndexes);
    }

    // given a height, determine the range in which no updates are needed
    public static void calculateBounds(MapChunk chunk, int height) {
        int minUpper = Integer.MAX_VALUE;
        int maxLower = Integer.MIN_VALUE;

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int floorIndex = chunk.scan.getFloorIndex(x, height, z);
                List<Floor> column = chunk.scan.getColumn(x, z);
                // this column is empty: skip
                if (column.isEmpty()) { continue; }

                // we are at the bottom of the world: floor above but none below
                if (floorIndex == -1) {
                    Floor above = column.getLast();
                    minUpper = Math.min(minUpper, above.height);
                }

                // we are at the surface: floor below but none above
                else if (floorIndex == 0) {
                    Floor below = column.getFirst();
                    maxLower = Math.max(maxLower, below.height);
                }
                // we are below the surface: update both upper and lower bounds
                else {
                    Floor above = column.get(floorIndex - 1);
                    Floor below = column.get(floorIndex);
                    minUpper = Math.min(minUpper, above.height);
                    maxLower = Math.max(maxLower, below.height);
                }
            }
        }
        chunk.upper = minUpper;
        chunk.lower = maxLower;
    }
}

package luominai.seismic.client.storage;

import luominai.seismic.client.SeismicClient;
import luominai.seismic.storage.Landmark;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.ChunkPos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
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

    public MapChunk getChunk(int chunkX, int chunkZ) {
        if (!containsChunkPos(chunkX, chunkZ)) { return null; }
        ChunkPos regionPos = new ChunkPos(chunkX >> 5, chunkZ >> 5);
        return this.get(regionPos).get(new ChunkPos(chunkX, chunkZ));
    }

    public int getHeightAtBlock(int blockX, int blockZ) {
        return getHeightAtBlock(blockX, blockZ, Integer.MAX_VALUE);
    }

    public int getHeightAtBlock(int blockX, int blockZ, int ceil) {
        MapChunk chunk = getChunkAtBlock(blockX, blockZ);
        return chunk.scan.getHeightAtColumn(Math.floorMod(blockX, 16), Math.floorMod(blockZ, 16), ceil);
    }

    public static void saveToFolder(MapStorage map, Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        map.forEach((pos, region) -> {
            try {
                NbtIo.writeCompressed(
                        MapRegion.toNbt(region),
                        dir.resolve("r.%s.%s.dat".formatted(region.pos.x(), region.pos.z()))
                );
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public static MapStorage loadFromFolder(Path dir) {
        MapStorage map = new MapStorage();
        try {
            Files.list(dir).forEach(file -> {
                try {
                    CompoundTag nbt = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
                    MapRegion region = MapRegion.fromNbt(nbt);
                    map.put(region.pos, region);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return map;
    }
}

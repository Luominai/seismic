package luominai.seismic.client.storage;

import luominai.seismic.client.SeismicClient;
import luominai.seismic.client.mapping.MapRenderer;
import luominai.seismic.storage.Floor;
import luominai.seismic.storage.Landmark;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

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

    public boolean containsBlock(BlockPos pos) { return containsChunk(ChunkPos.containing(pos)); }
    public boolean containsChunk(ChunkPos pos) {
        ChunkPos regionPos = new ChunkPos(pos.getRegionX(), pos.getRegionZ());
        return this.containsKey(regionPos) &&
                this.get(regionPos).containsKey(pos);
    }
    public boolean containsRegion(ChunkPos pos) { return containsKey(pos); }

    public Floor getFloor(BlockPos pos) { return getChunk(pos) == null ? null : getChunk(pos).scan.getFloor(pos.getX(), pos.getY(), pos.getZ()); }
    public int getHeight(BlockPos pos) { return getFloor(pos) == null ? Integer.MIN_VALUE : getFloor(pos).height; }
    public BlockState getBlock(BlockPos pos) { return getFloor(pos) == null ? Blocks.AIR.defaultBlockState() : getFloor(pos).block; }
    public MapChunk getChunk(BlockPos pos) { return getChunk(ChunkPos.containing(pos)); }
    public MapChunk getChunk(ChunkPos pos) {
        ChunkPos regionPos = new ChunkPos(pos.getRegionX(), pos.getRegionZ());
        if (containsChunk(pos)) {
            return this.get(regionPos).get(pos);
        }
        return null;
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
            for (Path file : Files.list(dir).toList()) {
                try {
                    CompoundTag nbt = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
                    MapRegion region = MapRegion.fromNbt(nbt);
                    map.put(region.pos, region);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return map;
    }
}

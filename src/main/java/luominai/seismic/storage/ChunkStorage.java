package luominai.seismic.storage;

import luominai.seismic.Seismic;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

public class ChunkStorage extends HashMap<ChunkPos, ChunkScan> {
    public Set<Long> chunksOnDisk = new HashSet<>();

    public boolean containsChunkInMemory(ChunkPos pos) { return containsKey(pos); }
//    public boolean containsChunkOnDisk(ChunkPos pos) { return chunksOnDisk.contains(pos.pack()); }
    public static void save(ChunkScan scan, Path dir) {
        try {
            Files.createDirectories(dir);
            NbtIo.writeCompressed(
                    ChunkScan.toNbt(scan),
                    dir.resolve("c.%s.%s.dat".formatted(scan.pos.x(), scan.pos.z()))
            );
        } catch (IOException e) {
            Seismic.LOGGER.info("Error saving chunk %s".formatted(scan.pos));
            throw new RuntimeException(e);
        }
    }
    public static ChunkStorage loadFromFolder(ResourceKey<Level> dim) { return loadFromFolder(getStorageDir(dim)); }
    public static ChunkStorage loadFromFolder(Path dir) {
        ChunkStorage storage = new ChunkStorage();
        try {
            Files.createDirectories(dir);
            Files.list(dir).forEach(file -> {
                try {
                    ChunkScan scan = ChunkScan.fromNbt(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()));
                    storage.put(scan.pos, scan);
                } catch (IOException e) {
                    Seismic.LOGGER.error("error loading %s". formatted(file.getFileName()));
//                    throw new RuntimeException(e);
                }
            });
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return storage;
    }
    public static Path getStorageDir(ResourceKey<Level> dim) {
        return Seismic.server.getWorldPath(LevelResource.ROOT).normalize()
                .resolve(Seismic.MOD_ID)
                .resolve("server")
                .resolve(dim.identifier().getPath());
    }
}

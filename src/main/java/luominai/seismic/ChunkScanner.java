package luominai.seismic;

import luominai.seismic.storage.ChunkScan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public class ChunkScanner {
    private final ServerLevel level;

    public ChunkScanner(ServerLevel level) {
        this.level = level;
    }

    // for the ChunkStatusTasksMixin. We know what the ChunkStatus will be, but the ChunkAccess doesn't reflect it yet
    public ChunkScan scanChunk(ChunkAccess chunk, ChunkStatus status) {
        int sectionIndex = chunk.getHighestFilledSectionIndex();
        int sectionY = chunk.getSectionYFromSectionIndex(sectionIndex);
        ChunkPos chunkPos = chunk.getPos();
        int maxY = (sectionY + 1) << 4; // this is so we start at the top of our section. sectionY = 0 -> maxY = 16
        int minX = chunkPos.getMinBlockX();
        int minZ = chunkPos.getMinBlockZ();
        ChunkScan scan = new ChunkScan(chunkPos, chunk.getMinY(), chunk.getMaxY(), status);

        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                BlockState prev = Blocks.AIR.defaultBlockState();

                for(int y = maxY; y >= chunk.getMinY(); y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState block = chunk.getBlockState(pos);
                    // record changes between non-solid and solid blocks
                    if (!block.getCollisionShape(level, pos).isEmpty() && prev.getCollisionShape(level, pos).isEmpty()) {
                        scan.setBlock(Math.floorMod(x, 16), y, Math.floorMod(z, 16), block);
                    }
                    // record changes between non-fluid and fluuid blocks
                    else if (!block.getFluidState().isEmpty() && prev.getFluidState().isEmpty()) {
                        scan.setBlock(Math.floorMod(x, 16), y, Math.floorMod(z, 16), block);
                    };
                    prev = block;
                }
            }
        }
        return scan;
    }

    public ChunkScan scanChunk(ChunkAccess chunk) {
        return scanChunk(chunk, chunk.getPersistedStatus());
    }

    public ChunkScan scanChunk(int chunkX, int chunkZ) {
        // use ServerChunkCache to get or generate the specified chunk up to the TERRAIN stage
        ChunkAccess chunk = level.getChunk(chunkX, chunkZ, ChunkStatus.TERRAIN, true);
        return scanChunk(chunk);
    }
}


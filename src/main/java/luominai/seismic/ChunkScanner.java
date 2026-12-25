package luominai.seismic;

import luominai.seismic.storage.ChunkScan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public class ChunkScanner {
    private final ServerLevel level;

    public ChunkScanner(ServerLevel level) {
        this.level = level;
    }

    public ChunkScan scanChunk(int chunkX, int chunkZ) {
        // use ServerChunkCache to get or generate the specified chunk up to the TERRAIN stage
        ChunkAccess chunk = level.getChunk(chunkX, chunkZ, ChunkStatus.TERRAIN);
        int sectionIndex = chunk.getHighestFilledSectionIndex();
        int sectionY = chunk.getSectionYFromSectionIndex(sectionIndex);
        int maxY = SectionPos.sectionToBlockCoord(sectionY);
        int minX = SectionPos.sectionToBlockCoord(chunkX);
        int minZ = SectionPos.sectionToBlockCoord(chunkZ);
        ChunkScan scan = new ChunkScan(new ChunkPos(chunkX, chunkX), chunk.getMinY(), chunk.getMaxY());

        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                BlockState prev = null;

                for(int y = maxY; y >= chunk.getMinY(); y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState block = chunk.getBlockState(pos);
                    // only record changes in block state to save on space
                    if (block == prev) { continue; }
                    scan.setBlockId(x & 15, y, z & 15, Block.getId(block));
                    prev = block;
                }
            }
        }
        return scan;
    }
}


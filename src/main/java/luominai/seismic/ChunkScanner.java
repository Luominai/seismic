package luominai.seismic;

import luominai.seismic.storage.ChunkScan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
        ChunkScan scan = new ChunkScan(new ChunkPos(chunkX, chunkZ), chunk.getMinY(), chunk.getMaxY());

        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                BlockState prev = Blocks.AIR.defaultBlockState();

                for(int y = maxY; y >= chunk.getMinY(); y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState block = chunk.getBlockState(pos);
                    // only record changes between non-solid and solid blocks
                    if (!block.getCollisionShape(level, pos).isEmpty() && prev.getCollisionShape(level, pos).isEmpty()) {
                        scan.setBlock(Math.floorMod(x, 16), y, Math.floorMod(z, 16), block);
                    }
                    prev = block;
                }
            }
        }
        return scan;
    }
}


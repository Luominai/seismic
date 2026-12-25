package luominai.seismic.storage;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class ChunkScan {
    List<List<Long>> columns = new ArrayList<>(16);
    public static final StreamCodec<ByteBuf, ChunkScan> STREAM_CODEC = StreamCodec.of(ChunkScan::encode, ChunkScan::decode);
    public ChunkPos pos;
    public int minY;
    public int maxY;
    public int height;

    public ChunkScan(ChunkPos pos, int minY, int maxY) {
        for (int i = 0; i < 256; i++) {
            columns.add(new ArrayList<>());
        }
        this.pos = pos;
        this.minY = minY;
        this.maxY = maxY;
        this.height = maxY - minY + 1;
    }

    public int getHeightAtColumn(int x, int z) { return getHeightAtColumn(x, z, Integer.MAX_VALUE); }
    /**
     * Gets the first non-air block in the column where y < {@code ceil}
     */
    public int getHeightAtColumn(int x, int z, int ceil) {
        for (Long pair : getColumn(x, z)) {
            boolean isAir = unpackBlockId(pair) != Block.getId(Blocks.AIR.defaultBlockState());
            if (!isAir && unpackY(pair) < ceil) {
                return unpackY(pair);
            }
        }
        return Integer.MIN_VALUE;
    }
    public List<Long> getColumn(int x, int z) { return columns.get((x << 4) + z); }
    public void setColumn(int x, int z, List<Long> column) { columns.set((x << 4) + z, column); }
    public void setBlockId(int x, int y, int z, int blockId) { getColumn(x, z).add(pack(y, blockId)); }
    public int getBlockId(int x, int y, int z) {
        int blockId = Block.getId(Blocks.AIR.defaultBlockState());
        for (Long pair : getColumn(x, z)) {
            if (y >= unpackY(pair)) {
                return blockId;
            }
            blockId = unpackBlockId(pair);
        }
        return blockId;
    }
    public BlockState getBlockState(int x, int y, int z) { return Block.stateById(getBlockId(x, y, z)); }

    public static long pack(int y, int blockId) { return ChunkPos.pack(y, blockId); }
    public static int unpackY(long pair) { return ChunkPos.getZ(pair); }
    public static int unpackBlockId(long pair) { return ChunkPos.getX(pair); }

    public static void encode(ByteBuf buf, ChunkScan scan) {
        ByteBufCodecs.VAR_LONG.encode(buf, scan.pos.pack());
        ByteBufCodecs.VAR_INT.encode(buf, scan.minY);
        ByteBufCodecs.VAR_INT.encode(buf, scan.maxY);
        for (List<Long> column : scan.columns) {
            ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()).encode(buf, column);
        }

    }
    public static ChunkScan decode(ByteBuf buf) {
        ChunkScan scan = new ChunkScan(
                ChunkPos.unpack(ByteBufCodecs.VAR_LONG.decode(buf)),
                ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf)
        );
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                scan.setColumn(x, z, ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()).decode(buf));
            }
        }
        return scan;
    }
}


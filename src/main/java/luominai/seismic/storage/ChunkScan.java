package luominai.seismic.storage;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class ChunkScan {
    List<List<Long>> columns = new ArrayList<>(16);
    public static final StreamCodec<ByteBuf, ChunkScan> STREAM_CODEC = StreamCodec.of(ChunkScan::encode, ChunkScan::decode);

    public ChunkScan() {
        for (int i = 0; i < 256; i++) {
            columns.add(new ArrayList<>());
        }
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
        for (List<Long> column : scan.columns) {
            ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()).encode(buf, column);
        }
    }
    public static ChunkScan decode(ByteBuf buf) {
        ChunkScan scan = new ChunkScan();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                scan.setColumn(x, z, ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()).decode(buf));
            }
        }
        return scan;
    }
}


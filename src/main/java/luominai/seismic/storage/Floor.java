package luominai.seismic.storage;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class Floor {
    public static StreamCodec<ByteBuf, Floor> STREAM_CODEC = StreamCodec.of(Floor::encode, Floor::decode);
    public int height;
    public BlockState block;
    public Floor(int height, BlockState block) {
        this.height = height;
        this.block = block;
    }

    public static void encode(ByteBuf buf, Floor floor) {
        ByteBufCodecs.VAR_INT.encode(buf, floor.height);
        ByteBufCodecs.VAR_INT.encode(buf, Block.getId(floor.block));
    }
    public static Floor decode(ByteBuf buf) {
        return new Floor(
                ByteBufCodecs.VAR_INT.decode(buf),
                Block.stateById(ByteBufCodecs.VAR_INT.decode(buf))
        );
    }
}

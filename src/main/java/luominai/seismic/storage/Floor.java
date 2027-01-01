package luominai.seismic.storage;

import io.netty.buffer.ByteBuf;
import luominai.seismic.Seismic;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class Floor {
    public static StreamCodec<RegistryFriendlyByteBuf, Floor> STREAM_CODEC = StreamCodec.of(Floor::encode, Floor::decode);
    public int height;
    public BlockState block;
    public Holder<Biome> biome;
    public ResourceKey<Level> dim;
    public boolean isCarved = false;
    public boolean isDiscovered = false;

    public Floor(int height, BlockState block, Holder<Biome> biome, ResourceKey<Level> dim) {
        this.height = height;
        this.block = block;
        this.biome = biome;
        this.dim = dim;
    }

    public static void encode(RegistryFriendlyByteBuf buf, Floor floor) {
        ByteBufCodecs.VAR_INT.encode(buf, floor.height);
        ByteBufCodecs.VAR_INT.encode(buf, Block.getId(floor.block));
        ByteBufCodecs.holderRegistry(Registries.BIOME).encode(buf, floor.biome);
        ResourceKey.streamCodec(Registries.DIMENSION).encode(buf, floor.dim);
        ByteBufCodecs.BOOL.encode(buf, floor.isCarved);
        ByteBufCodecs.BOOL.encode(buf, floor.isDiscovered);
    }
    public static Floor decode(RegistryFriendlyByteBuf buf) {
        Floor floor = new Floor(
                ByteBufCodecs.VAR_INT.decode(buf),
                Block.stateById(ByteBufCodecs.VAR_INT.decode(buf)),
                ByteBufCodecs.holderRegistry(Registries.BIOME).decode(buf),
                ResourceKey.streamCodec(Registries.DIMENSION).decode(buf)
        );
        floor.isCarved = ByteBufCodecs.BOOL.decode(buf);
        floor.isDiscovered = ByteBufCodecs.BOOL.decode(buf);
        return floor;
    }
    public static CompoundTag toNbt(Floor floor) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("height", floor.height);
        tag.putInt("block", Block.getId(floor.block));
        tag.putString("dim", floor.dim.identifier().toString());
        tag.putString("biome", floor.biome.unwrapKey().get().identifier().toString());
        tag.putBoolean("isCarved", floor.isCarved);
        tag.putBoolean("isDiscovered", floor.isDiscovered);
        return tag;
    }
    public static Floor fromNbt(CompoundTag tag) {
        int height = tag.getIntOr("height", Integer.MIN_VALUE);
        BlockState block = Block.stateById(tag.getIntOr("block", 0));
        ResourceKey<Level> dim = ResourceKey.create(
                Registries.DIMENSION,
                Identifier.parse(tag.getStringOr("dim", "minecraft:overworld"))
        );
        Holder<Biome> biome = Seismic.server.getLevel(dim).registryAccess().
                lookupOrThrow(Registries.BIOME)
                .getOrThrow(ResourceKey.create(
                    Registries.BIOME,
                    Identifier.parse(tag.getStringOr("biome", "minecraft:plains"))
                ));
        boolean isCarved = tag.getBooleanOr("isCarved", false);
        boolean isDiscovered = tag.getBooleanOr("isDiscovered", false);
        Floor floor = new Floor(height, block, biome, dim);
        floor.isCarved = isCarved;
        floor.isDiscovered = isDiscovered;
        return floor;
    }
}

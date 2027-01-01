package luominai.seismic.storage;

import io.netty.buffer.ByteBuf;
import luominai.seismic.Seismic;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.ArrayList;
import java.util.List;

public class ChunkScan {
    public List<List<Floor>> columns = new ArrayList<>(256);
    public static final StreamCodec<RegistryFriendlyByteBuf, ChunkScan> STREAM_CODEC = StreamCodec.of(ChunkScan::encode, ChunkScan::decode);
    public ChunkPos pos;
    public int minY;
    public int maxY;
    public int height;
    public ChunkStatus status;
    public ResourceKey<Level> dim;

    public ChunkScan(ChunkPos pos, int minY, int maxY, ChunkStatus status, ResourceKey<Level> dim) {
        for (int i = 0; i < 256; i++) {
            columns.add(new ArrayList<>());
        }
        this.pos = pos;
        this.minY = minY;
        this.maxY = maxY;
        this.height = maxY - minY + 1;
        this.status = status;
        this.dim = dim;
    }

    public List<Floor> getColumn(int x, int z) { return columns.get((x << 4) + z); }
    public void setColumn(int x, int z, List<Floor> column) { columns.set((x << 4) + z, column); }
    public void setBlock(int x, int y, int z, BlockState block, Holder<Biome> biome) {
        Floor floor = new Floor(y, block, biome, dim);
        if (getColumn(x, z).isEmpty()) {
            floor.isDiscovered = true;
        }
        getColumn(x, z).add(floor);
    }
    public Floor getDiscoveredFloor(int x, int y, int z) {
        int floorIndex = getDiscoveredFloorIndex(x, y, z);
        return floorIndex == -1 ? null : getColumn(Math.floorMod(x, 16), Math.floorMod(z, 16)).get(floorIndex);
    }
    public Floor getFloor(int x, int y, int z) {
        int floorIndex = getFloorIndex(x, y, z);
        return floorIndex == -1 ? null : getColumn(Math.floorMod(x, 16), Math.floorMod(z, 16)).get(floorIndex);
    }
    public int getDiscoveredFloorIndex(int x, int y, int z) {
        List<Floor> column = getColumn(Math.floorMod(x, 16), Math.floorMod(z, 16));
        for (int i = 0; i < column.size(); i++) {
            Floor floor = column.get(i);
            if (y >= floor.height && floor.isDiscovered) {
                return i;
            }
        }
        return -1;
    }
    public int getFloorIndex(int x, int y, int z) {
        List<Floor> column = getColumn(Math.floorMod(x, 16), Math.floorMod(z, 16));
        for (int i = 0; i < column.size(); i++) {
            Floor floor = column.get(i);
            // return the first index where the floor is below y.
            if (y >= floor.height) {
                return i;
            }
        }
        return -1;
    }
    public List<Floor> getFloors(int cameraY) {
        List<Floor> floors = new ArrayList<>(256);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                floors.add(getFloor(x, cameraY, z));
            }
        }
        return floors;
    }
    public interface FloorConsumer { void accept(int x, int z, Floor floor); }
    public void forEachFloor(FloorConsumer func, int cameraY) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                getFloor(x, cameraY, z);
                func.accept(x, z, getFloor(x, cameraY, z));
            }
        }
    }

    public static void encode(RegistryFriendlyByteBuf buf, ChunkScan scan) {
        ByteBufCodecs.VAR_LONG.encode(buf, scan.pos.pack());
        ByteBufCodecs.VAR_INT.encode(buf, scan.minY);
        ByteBufCodecs.VAR_INT.encode(buf, scan.maxY);
        ByteBufCodecs.VAR_INT.encode(buf, scan.status.getIndex());
        ResourceKey.streamCodec(Registries.DIMENSION).encode(buf, scan.dim);
        for (List<Floor> column : scan.columns) {
            Floor.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, column);
        }
    }
    public static ChunkScan decode(RegistryFriendlyByteBuf buf) {
        ChunkScan scan = new ChunkScan(
                ChunkPos.unpack(ByteBufCodecs.VAR_LONG.decode(buf)),
                ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf),
                ChunkStatus.getStatusList().get(ByteBufCodecs.VAR_INT.decode(buf)),
                ResourceKey.streamCodec(Registries.DIMENSION).decode(buf)
        );
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                scan.setColumn(x, z, Floor.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf));
            }
        }
        return scan;
    }
    public static CompoundTag toNbt(ChunkScan scan) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", scan.pos.x());
        tag.putInt("z", scan.pos.z());
        tag.putInt("minY", scan.minY);
        tag.putInt("maxY", scan.maxY);
        tag.putInt("status", scan.status.getIndex());
        tag.putString("dim", scan.dim.identifier().toString());
        ListTag colList = new ListTag();
        for (List<Floor> col : scan.columns) {
            ListTag floors = new ListTag();
            for (Floor floor : col) {
                floors.add(Floor.toNbt(floor));
            }
            colList.add(floors);
        }
        tag.put("columns", colList);
        return tag;
    }
    public static ChunkScan fromNbt(CompoundTag tag) {
        ChunkScan scan = new ChunkScan(
                new ChunkPos(tag.getIntOr("x", 0), tag.getIntOr("z", 0)),
                tag.getIntOr("minY", -64),
                tag.getIntOr("maxY", 319),
                ChunkStatus.getStatusList().get(tag.getIntOr("status", 0)),
                Seismic.server.registryAccess()
                        .lookupOrThrow(Registries.DIMENSION)
                        .getOrThrow(
                                ResourceKey.create(
                                        Registries.DIMENSION, Identifier.parse(
                                                tag.getStringOr("dim", "minecraft:overworld")
                                        )
                                )
                        )
                        .key()
        );
        ListTag columns = tag.getListOrEmpty("columns");
        for (int i = 0; i < columns.size(); i++) {
            ListTag floors = columns.getListOrEmpty(i);
            for (int j = 0; j < floors.size(); j++) {
                CompoundTag floor = floors.getCompoundOrEmpty(j);
                scan.columns.get(i).add(Floor.fromNbt(floor));
            }
        }
        return scan;
    }
}


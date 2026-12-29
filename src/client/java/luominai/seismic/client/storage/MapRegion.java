package luominai.seismic.client.storage;

import com.mojang.blaze3d.platform.NativeImage;
import luominai.seismic.Seismic;
import luominai.seismic.storage.ChunkScan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class MapRegion extends HashMap<ChunkPos, MapChunk>{
    public Identifier textureLocation;
    public ChunkPos pos;
    public TextureResources textureResources;
    public List<MapLayer> layers = new ArrayList<>();

    public MapRegion(ChunkPos pos) {
        this.pos = pos;
        textureLocation = Identifier.fromNamespaceAndPath(Seismic.MOD_ID, "map/r.%s.%s".formatted(pos.x(), pos.z()));
        textureResources = TextureResources.from2dImage(textureLocation::toString, new NativeImage(512, 512, true));
        Minecraft.getInstance().getTextureManager().registerProvider(textureLocation, new ExternalTextureProvider(textureResources));
    }

    public static CompoundTag toNbt(MapRegion region) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", region.pos.x());
        tag.putInt("z", region.pos.z());

        ListTag chunks = new ListTag();
        region.forEach((pos, chunk) -> {
            chunks.add(MapChunk.toNbt(chunk));
        });
        tag.put("chunks", chunks);
        return tag;
    }
    public static MapRegion fromNbt(CompoundTag tag) {
        MapRegion region = new MapRegion(new ChunkPos(
                tag.getIntOr("x", 0),
                tag.getIntOr("z", 0)
        ));
        ListTag chunks = tag.getListOrEmpty("chunks");
        for (int i = 0; i < chunks.size(); i++) {
            MapChunk chunk = MapChunk.fromNbt(chunks.getCompoundOrEmpty(i));
            region.put(chunk.pos, chunk);
        }
        return region;
    }
}

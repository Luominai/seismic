package luominai.seismic.client.storage;

import com.mojang.blaze3d.platform.NativeImage;
import luominai.seismic.Seismic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;

import java.util.HashMap;

public class MapRegion extends HashMap<ChunkPos, MapChunk>{
    public Identifier textureLocation;
    public ChunkPos pos;
    public TextureResources textureResources;

    public MapRegion(ChunkPos pos) {
        this.pos = pos;
        textureLocation = Identifier.fromNamespaceAndPath(Seismic.MOD_ID, "map/r.%s.%s".formatted(pos.x(), pos.z()));
        textureResources = TextureResources.from2dImage(textureLocation::toString, new NativeImage(512, 512, true));
        Minecraft.getInstance().getTextureManager().registerProvider(textureLocation, new ExternalTextureProvider(textureResources));
    }
}

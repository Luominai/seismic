package luominai.seismic.client.storage;

import com.mojang.blaze3d.platform.NativeImage;
import luominai.seismic.Seismic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;

public class MapLayer {
    public int height;
    public TextureResources textureResources;
    public Identifier textureLocation;

    public MapLayer(int height, ChunkPos pos) {
        this.height = height;
        textureLocation = Identifier.fromNamespaceAndPath(Seismic.MOD_ID, "map/r.%s.%s.%s".formatted(pos.x(), pos.z(), height));
        textureResources = TextureResources.from2dImage(textureLocation::toString, new NativeImage(512, 512, true));
    }
    public void upload() {
        Minecraft.getInstance().getTextureManager().registerProvider(textureLocation, new ExternalTextureProvider(textureResources));
    }
}

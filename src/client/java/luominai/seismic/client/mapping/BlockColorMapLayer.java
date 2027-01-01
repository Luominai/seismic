package luominai.seismic.client.mapping;

import com.mojang.blaze3d.platform.NativeImage;
import luominai.seismic.client.mixin.SpriteContentsAccessor;
import luominai.seismic.storage.ChunkScan;
import luominai.seismic.storage.Floor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BlockColorMapLayer extends MapLayer{
    public int seaLevel = 63;
    public float strength = 0.8f;
    public Map<BlockState, Integer> colors = new HashMap<>();

    @Override
    public int getColor(int x, int z, ChunkScan scan, int cameraY) {
        Floor floor = scan.getDiscoveredFloor(x, cameraY, z);
        if (floor == null) {
            return ARGB.white(255);
        }
        if (floor.block == Blocks.WATER.defaultBlockState()) {
            if (floor.biome.value().coldEnoughToSnow(new BlockPos(scan.pos.getBlockX(x), floor.height, scan.pos.getBlockZ(z)), seaLevel )) {
                return applyStrength(getUpperFaceColor(Blocks.ICE.defaultBlockState()));
            }
            return applyStrength(ARGB.multiply(
                    ARGB.color(255, floor.biome.value().getWaterColor()),
                    getUpperFaceColor(floor.block)
            ));
        }
        if (floor.block == Blocks.GRASS_BLOCK.defaultBlockState()) {
            if (floor.biome.value().coldEnoughToSnow(new BlockPos(scan.pos.getBlockX(x), floor.height, scan.pos.getBlockZ(z)), seaLevel )) {
                return applyStrength(getUpperFaceColor(Blocks.SNOW.defaultBlockState()));
            }
            return applyStrength(ARGB.multiply(
                    ARGB.color(255, floor.biome.value().getGrassColor(x, z)),
                    getUpperFaceColor(floor.block)
            ));
        }
        return applyStrength(getUpperFaceColor(floor.block));
//        if (floor.block == Blocks.WATER.defaultBlockState()) {
//            if (floor.biome.value().coldEnoughToSnow(
//                    new BlockPos(scan.pos.getBlockX(x), floor.height, scan.pos.getBlockZ(z)),
//                    seaLevel
//            )) {
//                return applyStrength(ARGB.color(255, Blocks.ICE.defaultMapColor().col));
//            }
//            return applyStrength(ARGB.color(255, floor.biome.value().getWaterColor()));
//        }
//        if (floor.block == Blocks.GRASS_BLOCK.defaultBlockState()) {
//            if (floor.biome.value().coldEnoughToSnow(
//                    new BlockPos(scan.pos.getBlockX(x), floor.height, scan.pos.getBlockZ(z)),
//                    seaLevel
//            )) {
//                return applyStrength(ARGB.color(255, Blocks.SNOW.defaultMapColor().col));
//            }
//            return ARGB.color(255, floor.biome.value().getGrassColor(x, z));
//        }
//        return applyStrength(getUpperFaceColor(floor.block));
//        if (floor.block == Blocks.GRASS_BLOCK.defaultBlockState()) {
//            if (floor.biome.value().coldEnoughToSnow(
//                    new BlockPos(scan.pos.getBlockX(x), floor.height, scan.pos.getBlockZ(z)),
//                    seaLevel
//            )) {
//                return applyStrength(ARGB.color(255, Blocks.SNOW.defaultMapColor().col));
//            }
//            return ARGB.color(255, floor.biome.value().getGrassColor(x, z));
//        }
//        if (floor.block == Blocks.WATER.defaultBlockState()) {
//            if (floor.biome.value().coldEnoughToSnow(
//                    new BlockPos(scan.pos.getBlockX(x), floor.height, scan.pos.getBlockZ(z)),
//                    seaLevel
//            )) {
//                return applyStrength(ARGB.color(255, Blocks.ICE.defaultMapColor().col));
//            }
//            return applyStrength(ARGB.color(255, floor.biome.value().getWaterColor()));
//        }
//        return applyStrength(ARGB.color(255, floor.block.getBlock().defaultMapColor().col));
    }

    public int applyStrength(int color) {
        return ARGB.color(
                255,
                (int) (255 + (ARGB.red(color) - 255) * strength),
                (int) (255 + (ARGB.green(color) - 255) * strength),
                (int) (255 + (ARGB.blue(color) - 255) * strength)
        );
    }

    public int getUpperFaceColor(BlockState block) {
        if (colors.containsKey(block)) {
            return colors.get(block);
        }

        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(block);
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(), parts);
        for (BlockStateModelPart part : parts) {
            List<BakedQuad> upFaces = part.getQuads(Direction.UP);
            NativeImage image = upFaces.isEmpty() ?
                    getImageFromParticleMaterial(model.particleMaterial()) :
                    getImageFromTopQuad(upFaces.getFirst());
            int totalRed = 0, totalGreen = 0, totalBlue = 0, numPixels = 0;
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int color = image.getPixel(x, z);
                    totalRed += ARGB.red(color);
                    totalGreen += ARGB.green(color);
                    totalBlue += ARGB.blue(color);
                    numPixels += 1;
                }
            }
            int avg = ARGB.color(255, totalRed / numPixels, totalGreen / numPixels, totalBlue / numPixels);
            if (!upFaces.isEmpty() && block != Blocks.GRASS_BLOCK.defaultBlockState()) {
                int tintIndex = upFaces.getFirst().materialInfo().tintIndex();
                if (tintIndex != -1) {
                    BlockTintSource tint = Minecraft.getInstance().getBlockColors().getTintSource(block, tintIndex);
                    avg = ARGB.multiply(tint.color(block), avg);
                }
            }
            colors.put(block, avg);
            return avg;
        }
        return ARGB.color(255, block.getBlock().defaultMapColor().col);
    }

    public NativeImage getImageFromTopQuad(BakedQuad quad) {
        TextureAtlasSprite sprite = quad.materialInfo().sprite();
        NativeImage image = ((SpriteContentsAccessor) sprite.contents()).seismic$image();
        return image;
    }

    public NativeImage getImageFromParticleMaterial(Material.Baked material) {
        TextureAtlasSprite sprite = material.sprite();
        NativeImage image = ((SpriteContentsAccessor) sprite.contents()).seismic$image();
        return image;
    }
}

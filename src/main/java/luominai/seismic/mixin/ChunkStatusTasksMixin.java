package luominai.seismic.mixin;

import luominai.seismic.Seismic;
import luominai.seismic.storage.ChunkScan;
import luominai.seismic.storage.ChunkStorage;
import luominai.seismic.storage.Floor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStatusTasks;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

@Mixin(ChunkStatusTasks.class)
public class ChunkStatusTasksMixin {
    // the work is completed of each step is done by the time each function runs
    // but the chunk's ChunkStatus isn't updated until later in ChunkPyramid / ChunkStep
    // injecting into those classes seems inconvenient so I'm sticking with this

    // NoiseBasedChunkGenerator line 259 creates a carving mask.
    // The carving mask has a function the determines if a block should be carved or not.
    // We can store this information and use it to hide carvers to reduce clutter in underground caves

    // ChunkTerrainBuilder line 69 gets a carving column from the mask.
    // the column has a isCarved function

    // fillColumn has a local bool carvedTopBlock. It's true anytime a solid block with a non-solid block above it
    // gets replaced with a non-solid block

    // this bool is used so that solid blocks below the carved block can update their block type
    // you wouldn't want the floor of a cave to become dirt because the carver deleted the blocks above

    @Inject(at = @At("TAIL"), method = "buildTerrain")
    private static void readTerrain(WorldGenContext context, ChunkStep step, StaticCache2D<GenerationChunkHolder> chunks, ChunkAccess chunk, CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) throws ExecutionException, InterruptedException {
        ResourceKey<Level> dim = context.level().dimension();
        ChunkScan scan = Seismic.getScanner(dim).scanChunk(cir.getReturnValue().get(), ChunkStatus.TERRAIN, dim);
        CarvingMask.Column[] mask = Seismic.carvingMasks.get(chunk);
        if (mask != null) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    CarvingMask.Column column = mask[(x << 4) + z];
                    if (column == null) {
                        continue;
                    }
                    for (Floor floor : scan.getColumn(x, z)) {
                        floor.isCarved = column.isCarved(floor.height + 1);
                    }
                }
            }
        }
        ChunkStorage storage = Seismic.getChunkStorage(dim);
        storage.put(chunk.getPos(), scan);
        ChunkStorage.save(scan, ChunkStorage.getStorageDir(dim));
    }

//    @Inject(at = @At("TAIL"), method = "generateFeatures")
//    private static void readTerrain(WorldGenContext context, ChunkStep step, StaticCache2D<GenerationChunkHolder> chunks, ChunkAccess chunk, CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) throws ExecutionException, InterruptedException {
//        ResourceKey<Level> dim = context.level().dimension();
//        ChunkScan scan = Seismic.getScanner(dim).scanChunk(cir.getReturnValue().get(), ChunkStatus.TERRAIN, dim);
//        ChunkStorage storage = Seismic.getChunkStorage(dim);
//        storage.put(chunk.getPos(), scan);
//        ChunkStorage.save(scan, ChunkStorage.getStorageDir(dim));
//    }
}

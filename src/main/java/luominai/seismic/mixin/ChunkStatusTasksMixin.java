package luominai.seismic.mixin;

import luominai.seismic.Seismic;
import luominai.seismic.storage.ChunkScan;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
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

    @Inject(at = @At("TAIL"), method = "buildTerrain")
    private static void readTerrain(WorldGenContext context, ChunkStep step, StaticCache2D<GenerationChunkHolder> chunks, ChunkAccess chunk, CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) throws ExecutionException, InterruptedException {
        ChunkScan scan = Seismic.getScanner(context.level().dimension()).scanChunk(cir.getReturnValue().get(), ChunkStatus.TERRAIN);
        Seismic.TERRAIN_SCANS.put(chunk.getPos(), scan);
    }
}

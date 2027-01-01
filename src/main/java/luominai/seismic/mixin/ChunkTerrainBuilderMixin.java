package luominai.seismic.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import luominai.seismic.Seismic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.ChunkTerrainBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;

@Mixin(ChunkTerrainBuilder.class)
public class ChunkTerrainBuilderMixin {
//    @Inject(method = "fillColumn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/CarvingMask$Column;isCarved(I)Z"))
//    public void readCarved(ChunkAccess chunk, NoiseColumn column, int blockX, int blockZ, CarvingMask.Column carvingColumn, Aquifer aquifer, CallbackInfo ci) {
//        ci.
//    }
//    @Inject(method = "fillColumn", at = @At(value = "STORE", target = ))
//    public boolean readCarved() {
//
//    }
//    @ModifyVariable(method = "fillColumn", at = @At(value = "STORE", target = "Lnet/minecraft/world/level/chunk/CarvingMask$Column;isCarved(I)V"))
//    public boolean readCarved() {
//
//    }
//    @ModifyExpressionValue(method = "fillColumn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/CarvingMask$Column;isCarved(I)Z"))
//    public boolean readCarved(boolean isCarved, @Local(argsOnly = true, name = "blockX") int blockX, @Local(argsOnly = true, name = "blockZ") int blockZ) {
//
//        return isCarved;
//    }
    @WrapOperation(method = "fillColumn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/CarvingMask$Column;isCarved(I)Z"))
    public boolean readCarved(CarvingMask.Column instance, int y, Operation<Boolean> original, @Local(argsOnly = true, name = "blockX") int blockX, @Local(argsOnly = true, name = "blockZ") int blockZ, @Local(argsOnly = true, name = "chunk") ChunkAccess chunk, @Local(argsOnly = true, name = "carvingColumn") CarvingMask.Column column) {
        boolean isCarved = original.call(instance, y);
        if (isCarved) {
            if (!Seismic.carvingMasks.containsKey(chunk)) {
                Seismic.carvingMasks.put(chunk, new CarvingMask.Column[256]);
            }
            CarvingMask.Column[] mask = Seismic.carvingMasks.get(chunk);
            mask[(Math.floorMod(blockX, 16) << 4) + Math.floorMod(blockZ, 16)] = column;
        }
        return isCarved;
    }

}

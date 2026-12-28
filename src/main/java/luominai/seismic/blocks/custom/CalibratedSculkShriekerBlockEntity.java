package luominai.seismic.blocks.custom;

import luominai.seismic.blocks.SeismicBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;

public class CalibratedSculkShriekerBlockEntity extends BlockEntity implements GameEventListener.Provider<VibrationSystem.Listener>, VibrationSystem {

    public CalibratedSculkShriekerBlockEntity(BlockPos worldPosition, BlockState blockState) {
        super(SeismicBlockEntities.CALIBRATED_SCULK_SHRIEKER_BLOCK_ENTITY, worldPosition, blockState);
    }

    @Override
    public Listener getListener() {
        return null;
    }

    @Override
    public Data getVibrationData() {
        return null;
    }

    @Override
    public User getVibrationUser() {
        return null;
    }
}

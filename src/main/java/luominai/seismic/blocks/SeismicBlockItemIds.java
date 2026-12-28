package luominai.seismic.blocks;

import luominai.seismic.Seismic;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;

public class SeismicBlockItemIds {
    private static BlockItemId create(String name) {
        Identifier id = Seismic.id(name);
        return BlockItemId.create(id, id);
    }

    public static final BlockItemId CALIBRATED_SCULK_SHRIEKER = create("calibrated_sculk_shrieker");
}

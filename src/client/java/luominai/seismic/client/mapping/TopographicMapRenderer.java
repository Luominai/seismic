package luominai.seismic.client.mapping;

import java.util.List;

public class TopographicMapRenderer extends MapRenderer{

    public TopographicMapRenderer() {
        super(List.of(
                new TerrainHeightMapLayer(),
//                new FluidColorMapLayer(),
                new BlockColorMapLayer(),
//                new CarverExclusionMapLayer(),
                new TerrainContoursMapLayer()
        ));
    }
}

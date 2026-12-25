package luominai.seismic.storage;

import net.minecraft.resources.Identifier;

public class Landmark {
    public double worldX;
    public double worldZ;
    public Identifier texture;
    public int width;
    public int height;

    public Landmark(double worldX, double worldZ, Identifier texture, int width, int height) {
        this.worldX = worldX;
        this.worldZ = worldZ;
        this.texture = texture;
        this.width = width;
        this.height = height;
    }
}

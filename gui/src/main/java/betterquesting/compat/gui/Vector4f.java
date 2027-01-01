package betterquesting.compat.gui;

/** LWJGL's four floats, used for GUI anchors. */
public class Vector4f implements ReadableVector4f
{
    public float x;
    public float y;
    public float z;
    public float w;

    public Vector4f()
    {
    }

    public Vector4f(float x, float y, float z, float w)
    {
        set(x, y, z, w);
    }

    public Vector4f(ReadableVector4f v)
    {
        this(v.getX(), v.getY(), v.getZ(), v.getW());
    }

    public void set(float x, float y, float z, float w)
    {
        this.x = x;
        this.y = y;
        this.z = z;
        this.w = w;
    }

    @Override public float getX() { return x; }
    @Override public float getY() { return y; }
    @Override public float getZ() { return z; }
    @Override public float getW() { return w; }
    public void setX(float x) { this.x = x; }
    public void setY(float y) { this.y = y; }
    public void setZ(float z) { this.z = z; }
    public void setW(float w) { this.w = w; }
}

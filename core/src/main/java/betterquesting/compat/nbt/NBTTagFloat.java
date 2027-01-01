package betterquesting.compat.nbt;

public class NBTTagFloat extends NBTPrimitive
{
    private final float data;

    public NBTTagFloat(float data)
    {
        this.data = data;
    }

    @Override public byte getId() { return 5; }
    @Override public long getLong() { return (long)data; }
    @Override public int getInt() { return floor(data); }
    @Override public short getShort() { return (short)(floor(data) & 65535); }
    @Override public byte getByte() { return (byte)(floor(data) & 255); }
    @Override public double getDouble() { return data; }
    @Override public float getFloat() { return (float)data; }
    @Override public NBTTagFloat copy() { return new NBTTagFloat(data); }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof NBTTagFloat && Float.valueOf(data).equals(((NBTTagFloat)obj).data);
    }

    @Override public int hashCode() { return Float.hashCode(data); }
    @Override public String toString() { return String.valueOf(data); }
}

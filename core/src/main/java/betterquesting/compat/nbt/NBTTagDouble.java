package betterquesting.compat.nbt;

public class NBTTagDouble extends NBTPrimitive
{
    private final double data;

    public NBTTagDouble(double data)
    {
        this.data = data;
    }

    @Override public byte getId() { return 6; }
    @Override public long getLong() { return (long)Math.floor(data); }
    @Override public int getInt() { return floor(data); }
    @Override public short getShort() { return (short)(floor(data) & 65535); }
    @Override public byte getByte() { return (byte)(floor(data) & 255); }
    @Override public double getDouble() { return data; }
    @Override public float getFloat() { return (float)data; }
    @Override public NBTTagDouble copy() { return new NBTTagDouble(data); }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof NBTTagDouble && Double.valueOf(data).equals(((NBTTagDouble)obj).data);
    }

    @Override public int hashCode() { return Double.hashCode(data); }
    @Override public String toString() { return String.valueOf(data); }
}

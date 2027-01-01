package betterquesting.compat.nbt;

public class NBTTagLong extends NBTPrimitive
{
    private final long data;

    public NBTTagLong(long data)
    {
        this.data = data;
    }

    @Override public byte getId() { return 4; }
    @Override public long getLong() { return data; }
    @Override public int getInt() { return (int)(data & -1L); }
    @Override public short getShort() { return (short)(int)(data & 65535L); }
    @Override public byte getByte() { return (byte)(int)(data & 255L); }
    @Override public double getDouble() { return data; }
    @Override public float getFloat() { return (float)data; }
    @Override public NBTTagLong copy() { return new NBTTagLong(data); }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof NBTTagLong && Long.valueOf(data).equals(((NBTTagLong)obj).data);
    }

    @Override public int hashCode() { return Long.hashCode(data); }
    @Override public String toString() { return String.valueOf(data); }
}

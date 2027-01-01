package betterquesting.compat.nbt;

public class NBTTagShort extends NBTPrimitive
{
    private final short data;

    public NBTTagShort(short data)
    {
        this.data = data;
    }

    @Override public byte getId() { return 2; }
    @Override public long getLong() { return data; }
    @Override public int getInt() { return (int)data; }
    @Override public short getShort() { return (short)data; }
    @Override public byte getByte() { return (byte)data; }
    @Override public double getDouble() { return data; }
    @Override public float getFloat() { return (float)data; }
    @Override public NBTTagShort copy() { return new NBTTagShort(data); }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof NBTTagShort && Short.valueOf(data).equals(((NBTTagShort)obj).data);
    }

    @Override public int hashCode() { return Short.hashCode(data); }
    @Override public String toString() { return String.valueOf(data); }
}

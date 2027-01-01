package betterquesting.compat.nbt;

public class NBTTagInt extends NBTPrimitive
{
    private final int data;

    public NBTTagInt(int data)
    {
        this.data = data;
    }

    @Override public byte getId() { return 3; }
    @Override public long getLong() { return data; }
    @Override public int getInt() { return (int)data; }
    @Override public short getShort() { return (short)data; }
    @Override public byte getByte() { return (byte)data; }
    @Override public double getDouble() { return data; }
    @Override public float getFloat() { return (float)data; }
    @Override public NBTTagInt copy() { return new NBTTagInt(data); }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof NBTTagInt && Integer.valueOf(data).equals(((NBTTagInt)obj).data);
    }

    @Override public int hashCode() { return Integer.hashCode(data); }
    @Override public String toString() { return String.valueOf(data); }
}

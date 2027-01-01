package betterquesting.compat.nbt;

public class NBTTagByte extends NBTPrimitive
{
    private final byte data;

    public NBTTagByte(byte data)
    {
        this.data = data;
    }

    @Override public byte getId() { return 1; }
    @Override public long getLong() { return data; }
    @Override public int getInt() { return (int)data; }
    @Override public short getShort() { return (short)data; }
    @Override public byte getByte() { return (byte)data; }
    @Override public double getDouble() { return data; }
    @Override public float getFloat() { return (float)data; }
    @Override public NBTTagByte copy() { return new NBTTagByte(data); }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof NBTTagByte && Byte.valueOf(data).equals(((NBTTagByte)obj).data);
    }

    @Override public int hashCode() { return Byte.hashCode(data); }
    @Override public String toString() { return String.valueOf(data); }
}

package betterquesting.compat.nbt;

import java.util.Arrays;

public class NBTTagByteArray extends NBTBase
{
    private final byte[] data;

    public NBTTagByteArray(byte[] data)
    {
        this.data = data;
    }

    public byte[] getByteArray() { return data; }

    @Override public byte getId() { return 7; }
    @Override public boolean isEmpty() { return data.length == 0; }
    @Override public NBTTagByteArray copy() { return new NBTTagByteArray(data.clone()); }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof NBTTagByteArray && Arrays.equals(data, ((NBTTagByteArray)obj).data);
    }

    @Override public int hashCode() { return Arrays.hashCode(data); }
    @Override public String toString() { return Arrays.toString(data); }
}

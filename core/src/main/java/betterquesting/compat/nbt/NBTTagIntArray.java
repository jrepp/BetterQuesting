package betterquesting.compat.nbt;

import java.util.Arrays;

public class NBTTagIntArray extends NBTBase
{
    private final int[] data;

    public NBTTagIntArray(int[] data)
    {
        this.data = data;
    }

    public int[] getIntArray() { return data; }

    @Override public byte getId() { return 11; }
    @Override public boolean isEmpty() { return data.length == 0; }
    @Override public NBTTagIntArray copy() { return new NBTTagIntArray(data.clone()); }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof NBTTagIntArray && Arrays.equals(data, ((NBTTagIntArray)obj).data);
    }

    @Override public int hashCode() { return Arrays.hashCode(data); }
    @Override public String toString() { return Arrays.toString(data); }
}

package betterquesting.compat.nbt;

import java.util.Arrays;

public class NBTTagLongArray extends NBTBase
{
    private final long[] data;

    public NBTTagLongArray(long[] data)
    {
        this.data = data;
    }

    @Override public byte getId() { return 12; }
    @Override public boolean isEmpty() { return data.length == 0; }
    @Override public NBTTagLongArray copy() { return new NBTTagLongArray(data.clone()); }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof NBTTagLongArray && Arrays.equals(data, ((NBTTagLongArray)obj).data);
    }

    @Override public int hashCode() { return Arrays.hashCode(data); }

    /** Same text as Minecraft 1.12, which NBTConverter.readLongArray parses. */
    @Override
    public String toString()
    {
        StringBuilder sb = new StringBuilder("[L;");
        for(int i = 0; i < data.length; i++)
        {
            if(i != 0) sb.append(',');
            sb.append(data[i]).append('L');
        }
        return sb.append(']').toString();
    }
}

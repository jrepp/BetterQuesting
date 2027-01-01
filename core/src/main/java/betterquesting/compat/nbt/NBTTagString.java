package betterquesting.compat.nbt;

public class NBTTagString extends NBTBase
{
    private final String data;

    public NBTTagString()
    {
        this("");
    }

    public NBTTagString(String data)
    {
        if(data == null) throw new NullPointerException("Null string not allowed");
        this.data = data;
    }

    public String getString() { return data; }

    @Override public byte getId() { return 8; }
    @Override public boolean isEmpty() { return data.isEmpty(); }
    @Override public NBTTagString copy() { return new NBTTagString(data); }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof NBTTagString && data.equals(((NBTTagString)obj).data);
    }

    @Override public int hashCode() { return data.hashCode(); }
    @Override public String toString() { return '"' + data.replace("\\", "\\\\").replace("\"", "\\\"") + '"'; }
}

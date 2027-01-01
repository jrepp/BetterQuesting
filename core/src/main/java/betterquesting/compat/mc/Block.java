package betterquesting.compat.mc;

/** An id only. No registry is consulted, so ids of missing mods are kept as they are. */
public class Block
{
    private final String registryName;

    public Block(String registryName)
    {
        this.registryName = registryName;
    }

    public String getRegistryName() { return registryName; }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof Block && registryName.equals(((Block)obj).registryName);
    }

    @Override public int hashCode() { return registryName.hashCode(); }
}

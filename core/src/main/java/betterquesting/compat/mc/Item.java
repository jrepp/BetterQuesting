package betterquesting.compat.mc;

/** An id only. No registry is consulted, so ids of missing mods are kept as they are. */
public class Item
{
    private final String registryName;

    public Item(String registryName)
    {
        this.registryName = registryName;
    }

    public String getRegistryName() { return registryName; }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof Item && registryName.equals(((Item)obj).registryName);
    }

    @Override public int hashCode() { return registryName.hashCode(); }
}

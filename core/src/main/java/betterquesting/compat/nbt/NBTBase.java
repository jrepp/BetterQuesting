package betterquesting.compat.nbt;

/** Stand-in for net.minecraft.nbt.NBTBase, reduced to what the data layer calls. */
public abstract class NBTBase
{
    public abstract byte getId();

    public abstract NBTBase copy();

    public boolean isEmpty()
    {
        return false;
    }
}

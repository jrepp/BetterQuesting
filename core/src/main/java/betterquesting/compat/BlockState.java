package betterquesting.compat;

import betterquesting.compat.nbt.NBTTagCompound;

/** The stand-in for a block that is broken or used. */
public interface BlockState
{
    boolean isAir();

    /** Is this the block saved as this 1.12 id and metadata? Metadata below 0 or 32767 means any. */
    boolean matches(String savedId, int meta);

    /** Is the block in this ore dictionary group? */
    boolean matchesOre(String oreDict);

    /** The block entity's data, or null. */
    NBTTagCompound getTileData();
}

package betterquesting.compat;

import betterquesting.compat.nbt.NBTTagCompound;

/** The stand-in for an entity that is killed, tamed, used or met. */
public interface Entity
{
    /** Is this the entity named by a saved id, or with subtypes a kind of it? False if the id means nothing here. */
    boolean isType(String savedId, boolean subtypes);

    /** Its current data, for the NBT comparisons. */
    NBTTagCompound writeToNBT();
}

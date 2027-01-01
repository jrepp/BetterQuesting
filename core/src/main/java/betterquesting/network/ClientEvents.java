package betterquesting.network;

import betterquesting.compat.nbt.NBTTagCompound;

/** What a client is told after messages from the server have been applied. */
public interface ClientEvents
{
    default void databaseChanged() {}

    /** The payload of a notice: icon, mainText, subText and sound. */
    default void notification(NBTTagCompound notice) {}
}

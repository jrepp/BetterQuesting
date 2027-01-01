package betterquesting.network;

import betterquesting.api.utils.BigItemStack;
import betterquesting.compat.nbt.NBTTagCompound;

import java.util.List;

/** What a client is told after messages from the server have been applied. */
public interface ClientEvents
{
    default void databaseChanged() {}

    /** The payload of a notice: icon, mainText, subText and sound. */
    default void notification(NBTTagCompound notice) {}

    /**
     * A loot chest was opened: show the loot window. The title is a language key or plain text, the stacks are live
     * ones with their whole count.
     */
    default void loot(String title, List<BigItemStack> rewards) {}
}

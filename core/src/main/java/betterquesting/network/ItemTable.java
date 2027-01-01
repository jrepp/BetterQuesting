package betterquesting.network;

import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;

import java.util.*;

/**
 * The client's table of what saved 1.12 items are today. A client has no data fixer, so the server sends it. This is an
 * addition to the original.
 */
public final class ItemTable
{
    private static final Map<NBTTagCompound, List<NBTTagCompound>> TABLE = new HashMap<>();

    /** The key of a saved stack: its NBT without the count. */
    public static NBTTagCompound key(ItemStack saved)
    {
        NBTTagCompound tag = saved.writeToNBT(new NBTTagCompound());
        tag.removeTag("Count");
        return tag;
    }

    /**
     * @return the current items, each {id, tag}. Empty if the item has no match, or is not in the quest book. The first
     * is the item itself; further ones stand for any damage or come from the ore dictionary.
     */
    public static synchronized List<NBTTagCompound> live(ItemStack saved)
    {
        return TABLE.getOrDefault(key(saved), Collections.emptyList()).stream().map(NBTTagCompound::copy).toList();
    }

    public static synchronized int size()
    {
        return TABLE.size();
    }

    static synchronized void reset()
    {
        TABLE.clear();
    }

    public static synchronized void read(NBTTagList list)
    {
        TABLE.clear();

        for(int i = 0; i < list.tagCount(); i++)
        {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            NBTTagList live = entry.getTagList("live", 10);
            List<NBTTagCompound> stacks = new ArrayList<>();
            for(int n = 0; n < live.tagCount(); n++) stacks.add(live.getCompoundTagAt(n));
            TABLE.put(entry.getCompoundTag("saved"), stacks);
        }
    }
}

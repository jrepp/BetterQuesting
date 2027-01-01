package betterquesting.network.handlers;

import betterquesting.compat.nbt.NBTTagCompound;

/** Id lists from a client: limited in length and without repeats, so that a small request can not ask for a huge answer. */
final class RequestIds
{
    static final int LIMIT = 10000;

    /** Null if the key is absent, which means everything. */
    static int[] read(NBTTagCompound tag, String key)
    {
        if(!tag.hasKey(key, 11)) return null;

        return java.util.Arrays.stream(tag.getIntArray(key)).limit(LIMIT).distinct().toArray();
    }
}

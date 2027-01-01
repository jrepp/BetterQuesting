package betterquesting.compat.nbt;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Backed by a HashMap like the 1.12 original, so keys are written in the same order as before.
 */
public class NBTTagCompound extends NBTBase
{
    private final Map<String,NBTBase> tagMap = new HashMap<>();

    public Set<String> getKeySet() { return tagMap.keySet(); }

    public void setTag(String key, NBTBase value)
    {
        if(value == null) throw new IllegalArgumentException("Invalid null NBT value with key " + key);
        tagMap.put(key, value);
    }

    public NBTBase getTag(String key) { return tagMap.get(key); }
    public void removeTag(String key) { tagMap.remove(key); }
    public boolean hasKey(String key) { return tagMap.containsKey(key); }

    /** Type 99 matches any number. */
    public boolean hasKey(String key, int type)
    {
        int id = getTagId(key);
        if(id == type) return true;
        return type == 99 && id >= 1 && id <= 6;
    }

    public byte getTagId(String key)
    {
        NBTBase tag = tagMap.get(key);
        return tag == null ? 0 : tag.getId();
    }

    public void setByte(String key, byte value) { tagMap.put(key, new NBTTagByte(value)); }

    public byte getByte(String key)
    {
        return hasKey(key, 99) ? ((NBTPrimitive)tagMap.get(key)).getByte() : (byte)0;
    }

    public void setShort(String key, short value) { tagMap.put(key, new NBTTagShort(value)); }

    public short getShort(String key)
    {
        return hasKey(key, 99) ? ((NBTPrimitive)tagMap.get(key)).getShort() : (short)0;
    }

    public void setInteger(String key, int value) { tagMap.put(key, new NBTTagInt(value)); }

    public int getInteger(String key)
    {
        return hasKey(key, 99) ? ((NBTPrimitive)tagMap.get(key)).getInt() : 0;
    }

    public void setLong(String key, long value) { tagMap.put(key, new NBTTagLong(value)); }

    public long getLong(String key)
    {
        return hasKey(key, 99) ? ((NBTPrimitive)tagMap.get(key)).getLong() : 0L;
    }

    public void setFloat(String key, float value) { tagMap.put(key, new NBTTagFloat(value)); }

    public float getFloat(String key)
    {
        return hasKey(key, 99) ? ((NBTPrimitive)tagMap.get(key)).getFloat() : 0F;
    }

    public void setDouble(String key, double value) { tagMap.put(key, new NBTTagDouble(value)); }

    public double getDouble(String key)
    {
        return hasKey(key, 99) ? ((NBTPrimitive)tagMap.get(key)).getDouble() : 0D;
    }

    public void setString(String key, String value) { tagMap.put(key, new NBTTagString(value)); }
    public void setByteArray(String key, byte[] value) { tagMap.put(key, new NBTTagByteArray(value)); }
    public void setIntArray(String key, int[] value) { tagMap.put(key, new NBTTagIntArray(value)); }
    public void setBoolean(String key, boolean value) { setByte(key, (byte)(value ? 1 : 0)); }
    public boolean getBoolean(String key) { return getByte(key) != 0; }

    public String getString(String key)
    {
        return hasKey(key, 8) ? ((NBTTagString)tagMap.get(key)).getString() : "";
    }

    public byte[] getByteArray(String key)
    {
        return hasKey(key, 7) ? ((NBTTagByteArray)tagMap.get(key)).getByteArray() : new byte[0];
    }

    public int[] getIntArray(String key)
    {
        return hasKey(key, 11) ? ((NBTTagIntArray)tagMap.get(key)).getIntArray() : new int[0];
    }

    public NBTTagCompound getCompoundTag(String key)
    {
        return hasKey(key, 10) ? (NBTTagCompound)tagMap.get(key) : new NBTTagCompound();
    }

    /** Returns an empty list if the tag is missing, is not a list, or holds another type. */
    public NBTTagList getTagList(String key, int type)
    {
        if(getTagId(key) == 9)
        {
            NBTTagList list = (NBTTagList)tagMap.get(key);
            if(!list.isEmpty() && list.getTagType() != type) return new NBTTagList();
            return list;
        }

        return new NBTTagList();
    }

    public void merge(NBTTagCompound other)
    {
        for(Map.Entry<String,NBTBase> entry : other.tagMap.entrySet())
        {
            NBTBase tag = entry.getValue();

            if(tag.getId() == 10 && hasKey(entry.getKey(), 10))
            {
                getCompoundTag(entry.getKey()).merge((NBTTagCompound)tag);
            } else
            {
                setTag(entry.getKey(), tag.copy());
            }
        }
    }

    @Override public byte getId() { return 10; }
    @Override public boolean isEmpty() { return tagMap.isEmpty(); }

    @Override
    public NBTTagCompound copy()
    {
        NBTTagCompound nbt = new NBTTagCompound();
        for(Map.Entry<String,NBTBase> entry : tagMap.entrySet()) nbt.tagMap.put(entry.getKey(), entry.getValue().copy());
        return nbt;
    }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof NBTTagCompound && tagMap.equals(((NBTTagCompound)obj).tagMap);
    }

    @Override public int hashCode() { return tagMap.hashCode(); }
    @Override public String toString() { return tagMap.toString(); }
}

package betterquesting.compat.nbt;

import betterquesting.api.api.QuestingAPI;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** A list of tags of one type. As in Minecraft, appending a different type is refused with a warning. */
public class NBTTagList extends NBTBase implements Iterable<NBTBase>
{
    private final List<NBTBase> tagList = new ArrayList<>();
    private byte tagType = 0;

    public void appendTag(NBTBase nbt)
    {
        if(nbt.getId() == 0)
        {
            QuestingAPI.getLogger().warn("Invalid TagEnd added to ListTag");
            return;
        }

        if(tagType == 0)
        {
            tagType = nbt.getId();
        } else if(tagType != nbt.getId())
        {
            QuestingAPI.getLogger().warn("Adding mismatching tag types to tag list");
            return;
        }

        tagList.add(nbt);
    }

    public void set(int idx, NBTBase nbt)
    {
        if(idx < 0 || idx >= tagList.size() || nbt.getId() != tagType) return;
        tagList.set(idx, nbt);
    }

    public NBTBase get(int idx) { return tagList.get(idx); }
    public int tagCount() { return tagList.size(); }
    public int getTagType() { return tagType; }

    public NBTTagCompound getCompoundTagAt(int i)
    {
        NBTBase tag = i >= 0 && i < tagList.size() ? tagList.get(i) : null;
        return tag instanceof NBTTagCompound ? (NBTTagCompound)tag : new NBTTagCompound();
    }

    public String getStringTagAt(int i)
    {
        if(i < 0 || i >= tagList.size()) return "";
        NBTBase tag = tagList.get(i);
        return tag instanceof NBTTagString ? ((NBTTagString)tag).getString() : tag.toString();
    }

    public int getIntAt(int i)
    {
        NBTBase tag = i >= 0 && i < tagList.size() ? tagList.get(i) : null;
        return tag instanceof NBTTagInt ? ((NBTTagInt)tag).getInt() : 0;
    }

    @Override public Iterator<NBTBase> iterator() { return tagList.iterator(); }
    @Override public byte getId() { return 9; }
    @Override public boolean isEmpty() { return tagList.isEmpty(); }

    @Override
    public NBTTagList copy()
    {
        NBTTagList list = new NBTTagList();
        list.tagType = tagType;
        for(NBTBase tag : tagList) list.tagList.add(tag.copy());
        return list;
    }

    @Override
    public boolean equals(Object obj)
    {
        return obj instanceof NBTTagList && tagType == ((NBTTagList)obj).tagType && tagList.equals(((NBTTagList)obj).tagList);
    }

    @Override public int hashCode() { return tagList.hashCode(); }
    @Override public String toString() { return tagList.toString(); }
}

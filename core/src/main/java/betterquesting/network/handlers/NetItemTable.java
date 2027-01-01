package betterquesting.network.handlers;

import betterquesting.api.api.QuestingAPI;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.IQuestLine;
import betterquesting.api2.storage.DBEntry;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.OreDictionary;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTBase;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.network.ItemTable;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.QuestLineDatabase;

import java.util.*;

/** Tells a client what the items of the quest book are today. An addition to the original; others ignore it. */
public class NetItemTable
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:item_table");
    private static final int STACK_LIMIT = 16;

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (message) -> {
            ItemTable.read(message.getTagList("data", 10));
            PacketTypeRegistry.INSTANCE.databaseChanged();
        });
    }

    /** @param player null for everyone */
    public static void sendSync(EntityPlayer player)
    {
        NBTTagCompound payload = new NBTTagCompound();
        payload.setTag("data", build());

        if(player != null)
        {
            PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, player);
        } else
        {
            PacketSender.INSTANCE.sendToAll(ID_NAME, payload);
        }
    }

    /** One entry for every distinct item that quests, tasks, rewards and chapters refer to, icons included. */
    public static NBTTagList build()
    {
        Map<NBTTagCompound, Entry> found = new LinkedHashMap<>();

        for(DBEntry<IQuest> quest : QuestDatabase.INSTANCE.getEntries())
        {
            collect(quest.getValue().writeToNBT(new NBTTagCompound()), found);
        }

        for(DBEntry<IQuestLine> chapter : QuestLineDatabase.INSTANCE.getEntries())
        {
            collect(chapter.getValue().writeToNBT(new NBTTagCompound(), null), found);
        }

        NBTTagList list = new NBTTagList();

        found.forEach((key, entry) -> {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setTag("saved", key);
            tag.setTag("live", live(entry));
            list.appendTag(tag);
        });

        return list;
    }

    /** The distinct saved items referred to anywhere under this tag. */
    public static List<ItemStack> itemsIn(NBTBase tag)
    {
        Map<NBTTagCompound, Entry> found = new LinkedHashMap<>();
        collect(tag, found);
        return found.values().stream().map((entry) -> entry.saved.copy()).toList();
    }

    private static final class Entry
    {
        final ItemStack saved;
        final Set<String> ores = new LinkedHashSet<>();

        Entry(ItemStack saved) { this.saved = saved; }
    }

    // Saved stacks are compounds with an id and a count or damage. Block types name a block and metadata.
    private static void collect(NBTBase tag, Map<NBTTagCompound, Entry> found)
    {
        if(tag instanceof NBTTagList)
        {
            for(NBTBase entry : (NBTTagList)tag) collect(entry, found);
            return;
        }

        if(!(tag instanceof NBTTagCompound)) return;
        NBTTagCompound compound = (NBTTagCompound)tag;

        if(compound.hasKey("id") && compound.hasKey("Count") && compound.hasKey("Damage"))
        {
            add(new ItemStack(compound), compound.getString("OreDict"), found);
            return; // What is inside an item's tag is not a quest item
        }

        if(compound.hasKey("blockID", 8))
        {
            int meta = compound.getInteger("meta");
            NBTTagCompound block = new NBTTagCompound();
            block.setString("id", compound.getString("blockID"));
            block.setByte("Count", (byte)1);
            block.setShort("Damage", (short)(meta < 0 ? OreDictionary.WILDCARD_VALUE : meta));
            add(new ItemStack(block), compound.getString("oreDict"), found);
            return;
        }

        for(String key : compound.getKeySet()) collect(compound.getTag(key), found);
    }

    private static void add(ItemStack saved, String ore, Map<NBTTagCompound, Entry> found)
    {
        if(saved.getItem().getRegistryName().equals("minecraft:air")) return;
        Entry entry = found.computeIfAbsent(ItemTable.key(saved), (k) -> new Entry(saved));
        if(!ore.isEmpty()) entry.ores.add(ore);
    }

    private static NBTTagList live(Entry entry)
    {
        ItemResolver resolver = ItemResolver.getInstance();
        List<ItemStack> stacks = new ArrayList<>(resolver.resolve(entry.saved));

        for(String ore : entry.ores)
        {
            stacks.addAll(resolver.oreStacks(ore, STACK_LIMIT));
        }

        NBTTagList list = new NBTTagList();
        Set<NBTTagCompound> seen = new HashSet<>();

        for(ItemStack stack : stacks)
        {
            if(list.tagCount() >= STACK_LIMIT) break;
            NBTTagCompound item = new NBTTagCompound();
            item.setString("id", stack.getItem().getRegistryName());
            NBTTagCompound tag = stack.hasTagCompound() ? (NBTTagCompound)stack.getTagCompound().copy() : new NBTTagCompound();
            // Damage is part of the tag today
            if(resolver.isDamageable(stack) && stack.getItemDamage() != OreDictionary.WILDCARD_VALUE) tag.setInteger("Damage", stack.getItemDamage());
            if(!tag.isEmpty()) item.setTag("tag", tag);
            if(seen.add(item)) list.appendTag(item);
        }

        return list;
    }
}

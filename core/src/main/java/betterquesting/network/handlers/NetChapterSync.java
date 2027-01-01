package betterquesting.network.handlers;

import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.compat.EntityPlayer;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.api.questing.IQuestLine;
import betterquesting.api2.storage.DBEntry;
import betterquesting.questing.QuestLineDatabase;
import java.util.List;

public class NetChapterSync
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:chapter_sync");

    public static void registerHandler()
    {
        PacketTypeRegistry.INSTANCE.registerServerHandler(ID_NAME, NetChapterSync::onServer);
    }

    public static void sendSync(EntityPlayer player, int[] chapterIDs)
    {
        if(chapterIDs != null && chapterIDs.length <= 0) return;

        NBTTagList data = new NBTTagList();
        final List<DBEntry<IQuestLine>> chapterSubset = chapterIDs == null ? QuestLineDatabase.INSTANCE.getEntries() : QuestLineDatabase.INSTANCE.bulkLookup(chapterIDs);

        for(DBEntry<IQuestLine> chapter : chapterSubset)
        {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("chapterID", chapter.getID());
            entry.setTag("config", chapter.getValue().writeToNBT(new NBTTagCompound(), null));
            data.appendTag(entry);
        }

        List<DBEntry<IQuestLine>> allSort = QuestLineDatabase.INSTANCE.getSortedEntries();
        int[] aryOrder = new int[allSort.size()];
        for(int i = 0; i < aryOrder.length; i++)
        {
            aryOrder[i] = allSort.get(i).getID();
        }

        NBTTagCompound payload = new NBTTagCompound();
        payload.setBoolean("merge", chapterIDs != null);
        payload.setTag("data", data);
        payload.setIntArray("order", aryOrder);

        if(player == null)
        {
            PacketSender.INSTANCE.sendToAll(ID_NAME, payload);
        } else
        {
            PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, player);
        }
    }

    private static void onServer(NBTTagCompound payload, EntityPlayer sender)
    {
        sendSync(sender, RequestIds.read(payload, "requestIDs"));
    }

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (message) -> {
            NBTTagList data = message.getTagList("data", 10);
            if(!message.getBoolean("merge")) QuestLineDatabase.INSTANCE.reset();

            for(int i = 0; i < data.tagCount(); i++)
            {
                NBTTagCompound tag = data.getCompoundTagAt(i);
                if(!tag.hasKey("chapterID", 99)) continue;
                int chapterID = tag.getInteger("chapterID");

                IQuestLine chapter = QuestLineDatabase.INSTANCE.getValue(chapterID);
                if(chapter == null) chapter = QuestLineDatabase.INSTANCE.createNew(chapterID);

                chapter.readFromNBT(tag.getCompoundTag("config"), false);
            }

            int[] aryOrder = message.getIntArray("order");
            for(int i = 0; i < aryOrder.length; i++)
            {
                QuestLineDatabase.INSTANCE.setOrderIndex(aryOrder[i], i);
            }
            PacketTypeRegistry.INSTANCE.databaseChanged();
        });
    }
}

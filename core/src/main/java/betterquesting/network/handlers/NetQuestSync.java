package betterquesting.network.handlers;

import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.MinecraftServer;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.api.api.QuestingAPI;
import betterquesting.api.questing.IQuest;
import betterquesting.api2.storage.DBEntry;
import betterquesting.questing.QuestDatabase;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class NetQuestSync
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:quest_sync");

    public static void registerHandler()
    {
        PacketTypeRegistry.INSTANCE.registerServerHandler(ID_NAME, NetQuestSync::onServer);
    }

    public static void quickSync(int questID, boolean config, boolean progress)
    {
        if(!config && !progress) return;

        int[] IDs = questID < 0 ? null : new int[]{questID};

        if(config) sendSync(null, IDs, true, false); // We're not sending progress in this pass.

        if(progress) // Send everyone's individual progression
        {
            MinecraftServer server = MinecraftServer.getInstance();
            if(server == null) return;

            for(EntityPlayer player : server.getPlayers())
            {
                sendSync(player, IDs, false, true); // Progression only this pass
            }
        }
    }

    public static void sendSync(EntityPlayer player, int[] questIDs, boolean config, boolean progress)
    {
        sendSync(player, questIDs, null, config, progress);
    }

    public static void sendSync(EntityPlayer player, int[] questIDs, int[] resetIDs, boolean config, boolean progress)
    {
        if((!config && !progress) || (questIDs != null && questIDs.length <= 0)) return;

        NBTTagList dataList = new NBTTagList();
        final List<DBEntry<IQuest>> questSubset = questIDs == null ? QuestDatabase.INSTANCE.getEntries() : QuestDatabase.INSTANCE.bulkLookup(questIDs);
        final List<UUID> pidList = player == null ? null : Collections.singletonList(QuestingAPI.getQuestingUUID(player));

        for(DBEntry<IQuest> entry : questSubset)
        {
            NBTTagCompound tag = new NBTTagCompound();

            if(config) tag.setTag("config", entry.getValue().writeToNBT(new NBTTagCompound()));
            if(progress) tag.setTag("progress", entry.getValue().writeProgressToNBT(new NBTTagCompound(), pidList));
            if(resetIDs != null) tag.setIntArray("resets", resetIDs);
            tag.setInteger("questID", entry.getID());
            dataList.appendTag(tag);
        }

        NBTTagCompound payload = new NBTTagCompound();
        payload.setBoolean("merge", !config || questIDs != null);
        payload.setTag("data", dataList);

        if(player == null)
        {
            PacketSender.INSTANCE.sendToAll(ID_NAME, payload);
        } else
        {
            PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, player);
        }
    }

    // A client only ever gets its own progress
    private static void onServer(NBTTagCompound payload, EntityPlayer sender)
    {
        sendSync(sender, RequestIds.read(payload, "requestIDs"), payload.getBoolean("getConfig"), payload.getBoolean("getProgress"));
    }

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (message) -> {
            NBTTagList data = message.getTagList("data", 10);
            boolean merge = message.getBoolean("merge");
            if(!merge) QuestDatabase.INSTANCE.reset();

            for(int i = 0; i < data.tagCount(); i++)
            {
                NBTTagCompound tag = data.getCompoundTagAt(i);
                if(!tag.hasKey("questID", 99)) continue;
                int questID = tag.getInteger("questID");

                IQuest quest = QuestDatabase.INSTANCE.getValue(questID);

                if(tag.hasKey("config", 10))
                {
                    if(quest == null) quest = QuestDatabase.INSTANCE.createNew(questID);
                    quest.readFromNBT(tag.getCompoundTag("config"));
                }

                if(tag.hasKey("progress", 10) && quest != null)
                {
                    quest.readProgressFromNBT(tag.getCompoundTag("progress"), merge);
                }
            }
            PacketTypeRegistry.INSTANCE.databaseChanged();
        });
    }
}

package betterquesting.network.handlers;

import betterquesting.network.PacketSender;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.EntityPlayer;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.rewards.IReward;
import betterquesting.api.api.QuestingAPI;
import betterquesting.api2.storage.DBEntry;
import betterquesting.compat.log.Level;
import betterquesting.core.BetterQuesting;
import betterquesting.questing.QuestDatabase;
import java.util.List;

public class NetQuestAction
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:quest_action");

    public static void registerHandler()
    {
        PacketTypeRegistry.INSTANCE.registerServerHandler(ID_NAME, NetQuestAction::onServer);
    }

    private static void onServer(NBTTagCompound message, EntityPlayer sender)
    {
        int action = !message.hasKey("action", 99) ? -1 : message.getInteger("action");
        int[] ids = RequestIds.read(message, "questIDs");
        if(ids == null) return;

        switch(action)
        {
            case 0:
                claimQuest(ids, sender);
                break;
            case 1:
                detectQuest(ids, sender);
                break;
            default:
                BetterQuesting.logger.log(Level.WARN, "Invalid quest user action '" + action + "' from " + sender.getName());
        }
    }

    public static void claimQuest(int[] questIDs, EntityPlayer player)
    {
        List<DBEntry<IQuest>> qLists = QuestDatabase.INSTANCE.bulkLookup(questIDs);

        for(DBEntry<IQuest> entry : qLists)
        {
            if(!entry.getValue().canClaim(player))
            {
                explainRefusal(entry, player);
                continue;
            }
            entry.getValue().claimReward(player);
        }
    }

    // A reward that can not be given keeps the claim open, and the player is told why
    private static void explainRefusal(DBEntry<IQuest> entry, EntityPlayer player)
    {
        IQuest quest = entry.getValue();
        if(!quest.isComplete(QuestingAPI.getQuestingUUID(player)) || quest.hasClaimed(QuestingAPI.getQuestingUUID(player))) return;

        for(DBEntry<IReward> reward : quest.getRewards().getEntries())
        {
            String reason = reward.getValue().getRefusal(player, entry);

            if(reason != null)
            {
                player.sendMessage(reason);
                return;
            }
        }
    }

    public static void detectQuest(int[] questIDs, EntityPlayer player)
    {
        List<DBEntry<IQuest>> qLists = QuestDatabase.INSTANCE.bulkLookup(questIDs);

        for(DBEntry<IQuest> entry : qLists)
        {
            entry.getValue().detect(player);
        }
    }

    public static void requestClaim(int[] questIDs)
    {
        request(0, questIDs);
    }

    public static void requestDetect(int[] questIDs)
    {
        request(1, questIDs);
    }

    private static void request(int action, int[] questIDs)
    {
        if(questIDs.length <= 0) return;

        NBTTagCompound payload = new NBTTagCompound();
        payload.setInteger("action", action);
        payload.setIntArray("questIDs", questIDs);
        PacketSender.INSTANCE.sendToServer(ID_NAME, payload);
    }
}

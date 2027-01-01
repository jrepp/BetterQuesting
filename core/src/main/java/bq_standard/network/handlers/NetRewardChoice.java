package bq_standard.network.handlers;

import java.util.UUID;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.EntityPlayer;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.api.api.QuestingAPI;
import betterquesting.api.questing.rewards.IReward;
import bq_standard.rewards.RewardChoice;
import betterquesting.api.questing.IQuest;
import betterquesting.questing.QuestDatabase;

public class NetRewardChoice
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("bq_standard:choice_reward");

    public static void registerHandler()
    {
        PacketTypeRegistry.INSTANCE.registerServerHandler(ID_NAME, NetRewardChoice::onServer);
    }

    public static void sendChoice(EntityPlayer player, int questID, int rewardID, int index)
    {
        NBTTagCompound payload = new NBTTagCompound();
        payload.setInteger("questID", questID);
        payload.setInteger("rewardID", rewardID);
        payload.setInteger("selection", index);
        PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, player);
    }

    private static void onServer(NBTTagCompound tag, EntityPlayer sender)
    {
        int qID = tag.hasKey("questID", 99)? tag.getInteger("questID") : -1;
        int rID = tag.hasKey("rewardID", 99)? tag.getInteger("rewardID") : -1;
        int sel = tag.hasKey("selection", 99)? tag.getInteger("selection") : -1;

        if(qID < 0 || rID < 0) return;

        IQuest quest = QuestDatabase.INSTANCE.getValue(qID);
        IReward reward = quest == null? null : quest.getRewards().getValue(rID);

        if(reward instanceof RewardChoice)
        {
            ((RewardChoice)reward).setSelection(QuestingAPI.getQuestingUUID(sender), sel);
            sendChoice(sender, qID, rID, sel);
        }
    }

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (message) -> {
            int qID = message.hasKey("questID", 99)? message.getInteger("questID") : -1;
            int rID = message.hasKey("rewardID", 99)? message.getInteger("rewardID") : -1;
            int sel = message.hasKey("selection", 99)? message.getInteger("selection") : -1;
            UUID self = PacketTypeRegistry.INSTANCE.getClientPlayer();

            if(qID < 0 || rID < 0 || self == null) return;

            IQuest quest = QuestDatabase.INSTANCE.getValue(qID);
            IReward reward = quest == null? null : quest.getRewards().getValue(rID);

            if(reward instanceof RewardChoice)
            {
                ((RewardChoice)reward).setSelection(self, sel);
                PacketTypeRegistry.INSTANCE.databaseChanged();
            }
        });
    }

    public static void requestChoice(int questID, int rewardID, int index)
    {
        NBTTagCompound payload = new NBTTagCompound();
        payload.setInteger("questID", questID);
        payload.setInteger("rewardID", rewardID);
        payload.setInteger("selection", index);
        PacketSender.INSTANCE.sendToServer(ID_NAME, payload);
    }
}

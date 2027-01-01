package bq_standard.network.handlers;

import betterquesting.network.PacketSender;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.EntityPlayer;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.api.api.QuestingAPI;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.storage.QuestSettings;
import bq_standard.tasks.TaskCheckbox;
import betterquesting.api.questing.IQuest;
import betterquesting.questing.QuestDatabase;

public class NetTaskCheckbox
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("bq_standard:task_checkbox");

    public static void registerHandler()
    {
        PacketTypeRegistry.INSTANCE.registerServerHandler(ID_NAME, NetTaskCheckbox::onServer);
    }

    private static void onServer(NBTTagCompound message, EntityPlayer player)
    {
        int qId = message.hasKey("questID", 99) ? message.getInteger("questID") : -1;
        int tId = message.hasKey("taskID", 99) ? message.getInteger("taskID") : -1;

        if(qId >= 0 && tId >= 0) check(player, qId, tId);
    }

    public static void check(EntityPlayer player, int qId, int tId)
    {
        IQuest quest = QuestDatabase.INSTANCE.getValue(qId);
        if(quest == null) return;
        ITask task = quest.getTasks().getValue(tId);

        // The original did not ask whether the quest is open to this player. A client can not be trusted to.
        if(task instanceof TaskCheckbox && (quest.isUnlocked(QuestingAPI.getQuestingUUID(player)) || QuestSettings.INSTANCE.canUserEdit(player)))
        {
            task.setComplete(QuestingAPI.getQuestingUUID(player));
            player.questCache.markQuestDirty(qId);
        }
    }

    public static void requestClick(int questID, int taskID)
    {
        NBTTagCompound payload = new NBTTagCompound();
        payload.setInteger("questID", questID);
        payload.setInteger("taskID", taskID);
        PacketSender.INSTANCE.sendToServer(ID_NAME, payload);
    }
}

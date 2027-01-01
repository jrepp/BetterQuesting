package betterquesting.compat.gui;

import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.rewards.IReward;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.api2.storage.DBEntry;
import betterquesting.compat.nbt.NBTTagCompound;
import bq_standard.rewards.RewardChoice;

import java.util.UUID;

/** QuestInstance.canClaim and canSubmit, which need a player and so are not in core. They only decide button states. */
public final class QuestRules
{
    public static boolean canClaim(IQuest quest, UUID playerID)
    {
        if(quest.getCompletionInfo(playerID) == null || quest.hasClaimed(playerID) || canSubmit(quest, playerID))
        {
            return false;
        }

        for(DBEntry<IReward> rew : quest.getRewards().getEntries())
        {
            // Of the expansion's rewards only the choice can refuse
            if(rew.getValue() instanceof RewardChoice)
            {
                RewardChoice choice = (RewardChoice)rew.getValue();
                int selected = choice.getSelecton(playerID);
                if(choice.choices.size() > 0 && (selected < 0 || selected >= choice.choices.size())) return false;
            }
        }

        return true;
    }

    public static boolean canSubmit(IQuest quest, UUID playerID)
    {
        NBTTagCompound entry = quest.getCompletionInfo(playerID);
        if(entry == null) return true;

        if(!entry.getBoolean("claimed") && quest.getProperty(NativeProps.REPEAT_TIME) >= 0) // Complete but repeatable
        {
            if(quest.getTasks().size() <= 0) return true;

            int done = 0;

            for(DBEntry<ITask> tsk : quest.getTasks().getEntries())
            {
                if(tsk.getValue().isComplete(playerID)) done += 1;
            }

            return !quest.getProperty(NativeProps.LOGIC_TASK).getResult(done, quest.getTasks().size());
        }

        return false;
    }
}

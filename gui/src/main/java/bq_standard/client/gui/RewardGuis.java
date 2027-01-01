package bq_standard.client.gui;

import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.rewards.IReward;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.panels.IGuiPanel;
import betterquesting.api2.storage.DBEntry;
import bq_standard.client.gui.rewards.*;
import bq_standard.rewards.*;

/** IReward.getRewardGui of the original, which core's rewards cannot have. */
public final class RewardGuis
{
    public static IGuiPanel create(IReward reward, IGuiRect rect, DBEntry<IQuest> quest)
    {
        if(reward instanceof RewardChoice) return new PanelRewardChoice(rect, quest, (RewardChoice)reward);
        if(reward instanceof RewardCommand) return new PanelRewardCommand(rect, (RewardCommand)reward);
        if(reward instanceof RewardItem) return new PanelRewardItem(rect, (RewardItem)reward);
        if(reward instanceof RewardRecipe) return new PanelRewardRecipe(rect, (RewardRecipe)reward);
        if(reward instanceof RewardScoreboard) return new PanelRewardScoreboard(rect, (RewardScoreboard)reward);
        if(reward instanceof RewardXP) return new PanelRewardXP(rect, (RewardXP)reward);
        // Placeholders have no panel
        return null;
    }
}

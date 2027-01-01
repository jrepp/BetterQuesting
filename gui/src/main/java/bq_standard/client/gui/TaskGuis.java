package bq_standard.client.gui;

import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.panels.IGuiPanel;
import betterquesting.api2.storage.DBEntry;
import bq_standard.client.gui.tasks.*;
import bq_standard.tasks.*;

/** ITask.getTaskGui of the original, which core's tasks cannot have. */
public final class TaskGuis
{
    public static IGuiPanel create(ITask task, IGuiRect rect, DBEntry<IQuest> quest)
    {
        if(task instanceof TaskAdvancement) return new PanelTaskAdvancement(rect, (TaskAdvancement)task);
        if(task instanceof TaskBlockBreak) return new PanelTaskBlockBreak(rect, (TaskBlockBreak)task);
        if(task instanceof TaskCheckbox) return new PanelTaskCheckbox(rect, quest, (TaskCheckbox)task);
        if(task instanceof TaskCrafting) return new PanelTaskCrafting(rect, (TaskCrafting)task);
        if(task instanceof TaskFluid) return new PanelTaskFluid(rect, (TaskFluid)task);
        if(task instanceof TaskHunt) return new PanelTaskHunt(rect, (TaskHunt)task);
        if(task instanceof TaskInteractEntity) return new PanelTaskInteractEntity(rect, (TaskInteractEntity)task);
        if(task instanceof TaskInteractItem) return new PanelTaskInteractItem(rect, (TaskInteractItem)task);
        if(task instanceof TaskLocation) return new PanelTaskLocation(rect, (TaskLocation)task);
        if(task instanceof TaskMeeting) return new PanelTaskMeeting(rect, (TaskMeeting)task);
        if(task instanceof TaskRetrieval) return new PanelTaskRetrieval(rect, (TaskRetrieval)task);
        if(task instanceof TaskScoreboard) return new PanelTaskScoreboard(rect, (TaskScoreboard)task);
        if(task instanceof TaskTame) return new PanelTaskTame(rect, (TaskTame)task);
        if(task instanceof TaskXP) return new PanelTaskXP(rect, (TaskXP)task);
        // Trigger tasks and placeholders have no panel
        return null;
    }
}

package bq_standard.client.gui.tasks;

import betterquesting.compat.gui.QuestGui;
import betterquesting.api2.client.gui.misc.GuiAlign;
import betterquesting.api2.client.gui.misc.GuiPadding;
import betterquesting.api2.client.gui.misc.GuiTransform;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.panels.CanvasEmpty;
import betterquesting.api2.client.gui.panels.content.PanelTextBox;
import betterquesting.api2.client.gui.themes.presets.PresetColor;
import betterquesting.api2.utils.QuestTranslation;
import bq_standard.tasks.TaskMeeting;
import betterquesting.compat.gui.Minecraft;
import betterquesting.compat.mc.ResourceLocation;

public class PanelTaskMeeting extends CanvasEmpty
{
    private final TaskMeeting task;
    
    public PanelTaskMeeting(IGuiRect rect, TaskMeeting task)
    {
        super(rect);
        this.task = task;
    }
    
    @Override
    public void initPanel()
    {
        super.initPanel();
    
        
		String tnm = QuestGui.backend().entityName(task.idName);
        
        this.addPanel(new PanelTextBox(new GuiTransform(GuiAlign.TOP_EDGE, new GuiPadding(0, 0, 0, -16), 0), QuestTranslation.translate("bq_standard.gui.meet", tnm) + " x" + task.amount).setAlignment(1).setColor(PresetColor.TEXT_MAIN.getColor()));
        
    }
}

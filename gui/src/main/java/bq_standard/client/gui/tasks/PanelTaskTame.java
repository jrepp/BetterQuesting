package bq_standard.client.gui.tasks;

import betterquesting.compat.gui.QuestGui;
import betterquesting.api.api.QuestingAPI;
import betterquesting.api2.client.gui.misc.GuiAlign;
import betterquesting.api2.client.gui.misc.GuiPadding;
import betterquesting.api2.client.gui.misc.GuiTransform;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.panels.CanvasEmpty;
import betterquesting.api2.client.gui.panels.content.PanelTextBox;
import betterquesting.api2.client.gui.themes.presets.PresetColor;
import betterquesting.api2.utils.QuestTranslation;
import bq_standard.tasks.TaskTame;
import betterquesting.compat.gui.Minecraft;
import betterquesting.compat.mc.ResourceLocation;

public class PanelTaskTame extends CanvasEmpty
{
    private final TaskTame task;
    
    public PanelTaskTame(IGuiRect rect, TaskTame task)
    {
        super(rect);
        this.task = task;
    }
    
    @Override
    public void initPanel()
    {
        super.initPanel();
    
        
        int progress = task.getUsersProgress(Minecraft.getMinecraft().playerId());
		String tnm = QuestGui.backend().entityName(task.idName);
        
        this.addPanel(new PanelTextBox(new GuiTransform(GuiAlign.TOP_EDGE, new GuiPadding(0, 0, 0, -16), 0), QuestTranslation.translate("bq_standard.gui.tame", tnm) + " " + progress + "/" + task.required).setAlignment(1).setColor(PresetColor.TEXT_MAIN.getColor()));
        
    }
}

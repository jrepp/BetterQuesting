package bq_standard.client.gui.tasks;

import betterquesting.compat.mc.StringUtils;
import betterquesting.compat.gui.QuestGui;
import betterquesting.compat.gui.GuiBackend;
import betterquesting.api.api.QuestingAPI;
import betterquesting.api.utils.RenderUtils;
import betterquesting.api2.client.gui.misc.GuiAlign;
import betterquesting.api2.client.gui.misc.GuiPadding;
import betterquesting.api2.client.gui.misc.GuiTransform;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.panels.CanvasEmpty;
import betterquesting.api2.client.gui.panels.content.PanelGeneric;
import betterquesting.api2.client.gui.panels.content.PanelTextBox;
import betterquesting.api2.client.gui.resources.colors.IGuiColor;
import betterquesting.api2.client.gui.resources.textures.IGuiTexture;
import betterquesting.api2.client.gui.themes.presets.PresetColor;
import betterquesting.api2.utils.QuestTranslation;
import bq_standard.tasks.TaskLocation;
import betterquesting.compat.gui.Minecraft;
import betterquesting.compat.gui.GlStateManager;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.gui.TextFormatting;


public class PanelTaskLocation extends CanvasEmpty
{
    private final TaskLocation task;
    
    public PanelTaskLocation(IGuiRect rect, TaskLocation task)
    {
        super(rect);
        this.task = task;
    }
    
    @Override
    public void initPanel()
    {
        super.initPanel();
        
        String desc = QuestTranslation.translate(task.name);
        
        if(!task.hideInfo)
        {
            desc += " (" + QuestGui.backend().dimensionName(task.dim) + ")";
            
            if(task.range >= 0)
            {
                desc += "\n" + QuestTranslation.translate("bq_standard.gui.location", "(" + task.x + ", " + task.y + ", " + task.z + ")");
                GuiBackend.PlayerPosition pos = QuestGui.backend().playerPosition();
                if(pos != null) desc += "\n" + QuestTranslation.translate("bq_standard.gui.distance", (int)pos.distance(task.x, task.y, task.z) + "m");
            }
            
            if(!StringUtils.isNullOrEmpty(task.biome))
            {
                desc += "\n" + QuestTranslation.translate("bq_standard.gui.biome", task.biome);
            }
            
            if(!StringUtils.isNullOrEmpty(task.structure))
            {
                desc += "\n" + QuestTranslation.translate("bq_standard.gui.structure", task.structure);
            }
        }
        
        if(task.isComplete(Minecraft.getMinecraft().playerId()))
        {
            desc += "\n" + TextFormatting.BOLD + TextFormatting.GREEN + QuestTranslation.translate("bq_standard.gui.found");
        } else
        {
            desc += "\n" + TextFormatting.BOLD + TextFormatting.RED + QuestTranslation.translate("bq_standard.gui.undiscovered");
        }
        
        this.addPanel(new PanelTextBox(new GuiTransform(GuiAlign.FULL_BOX, new GuiPadding(0, 0, 0, 0), 0), desc).setColor(PresetColor.TEXT_MAIN.getColor()));
        
        IGuiTexture texCompass = new IGuiTexture()
        {
            @Override
            public void drawTexture(int x, int y, int width, int height, float zDepth, float partialTick)
            {
                drawTexture(x, y, width, height, zDepth, partialTick, null);
            }
    
            @Override
            public void drawTexture(int x, int y, int width, int height, float zDepth, float partialTick, IGuiColor color)
            {
                Minecraft mc = Minecraft.getMinecraft();
                GuiBackend.PlayerPosition pos = QuestGui.backend().playerPosition();
                
		        double la = pos == null ? 0 : Math.atan2(task.z - pos.z, task.x - pos.x);
                int radius = width/2 - 12;
                int cx = x + width/2;
                int cy = y + height/2;
                int dx = (int)(Math.cos(la) * radius);
                int dy = (int)(Math.sin(la) * -radius);
                int txtClr = color == null ? 0xFFFFFFFF : color.getRGB();
                
                QuestGui.backend().fillRect(cx - radius, cy - radius, radius * 2, radius * 2, 0xFF000000);
                RenderUtils.DrawLine(cx - radius, cy - radius, cx + radius, cy - radius, 4,txtClr);
                RenderUtils.DrawLine(cx - radius, cy - radius, cx - radius, cy + radius, 4, txtClr);
                RenderUtils.DrawLine(cx + radius, cy + radius, cx + radius, cy - radius, 4, txtClr);
                RenderUtils.DrawLine(cx + radius, cy + radius, cx - radius, cy + radius, 4, txtClr);
                mc.fontRenderer.drawString(TextFormatting.BOLD + "N", cx - 4, cy - radius - 9, txtClr);
                mc.fontRenderer.drawString(TextFormatting.BOLD + "S", cx - 4, cy + radius + 2, txtClr);
                mc.fontRenderer.drawString(TextFormatting.BOLD + "E", cx + radius + 2, cy - 4, txtClr);
                mc.fontRenderer.drawString(TextFormatting.BOLD + "W", cx - radius - 8, cy - 4, txtClr);
                
                if(task.hideInfo || task.range < 0 || pos == null || pos.dimension != task.dim)
                {
                    GlStateManager.pushMatrix();
                    GlStateManager.scale(2F, 2F, 2F);
                    mc.fontRenderer.drawString(TextFormatting.BOLD + "?", cx/2 - 4, cy/2 - 4 , 0xFFFF0000);
                    GlStateManager.popMatrix();
                } else
                {
                    RenderUtils.DrawLine(cx, cy, cx + dx, cy - dy, 4, 0xFFFF0000);
                }
            }
    
            @Override
            public ResourceLocation getTexture()
            {
                return null;
            }
    
            @Override
            public IGuiRect getBounds()
            {
                return null;
            }
        };
        
        int innerSize = Math.min(this.getTransform().getWidth(), (int)Math.floor(this.getTransform().getHeight() * 0.5D));
        PanelGeneric panelCompass = new PanelGeneric(new GuiTransform(GuiAlign.BOTTOM_RIGHT, -innerSize, -innerSize, innerSize, innerSize, -1), texCompass, PresetColor.TEXT_MAIN.getColor());
        this.addPanel(panelCompass);
        panelCompass.setEnabled(task.range >= 0 && !task.hideInfo);
    }
    

}

package betterquesting.api2.client.gui.panels.content;

import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.themes.presets.PresetTexture;

/** A bar that fills from the left. Shows nothing in themes without one. */
public class PanelProgress extends PanelGeneric
{
    private float progress;
    
    public PanelProgress(IGuiRect rect, float progress)
    {
        super(rect, PresetTexture.PROGRESS_0.getTexture());
        this.progress = progress;
    }
    
    public void setProgress(float progress)
    {
        this.progress = progress;
    }
    
    @Override
    public void drawPanel(int mx, int my, float partialTick)
    {
        super.drawPanel(mx, my, partialTick);
        IGuiRect rect = getTransform();
        // Something to see from the first step on, and full only when all is done
        int width = progress >= 1F ? rect.getWidth() : Math.min(rect.getWidth() - 1, (int)Math.ceil(rect.getWidth() * progress));
        if(progress > 0F) PresetTexture.PROGRESS_1.getTexture().drawTexture(rect.getX(), rect.getY(), width, rect.getHeight(), 0F, partialTick);
    }
}

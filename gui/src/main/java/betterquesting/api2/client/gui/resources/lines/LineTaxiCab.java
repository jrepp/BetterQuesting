package betterquesting.api2.client.gui.resources.lines;

import betterquesting.compat.gui.QuestGui;

import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.resources.colors.IGuiColor;
import betterquesting.compat.gui.MathHelper;

public class LineTaxiCab implements IGuiLine
{
    private final float bias;
    private final boolean isVertical;
    private final short stipMask;
    private final int stipScale;
    
    public LineTaxiCab()
    {
        this(0.5F, false, 1, (short)0xFFFF);
    }
    
    public LineTaxiCab(float bias, boolean isVertical, int stipScale, short stipMask)
    {
        this.bias = MathHelper.clamp(bias, 0F, 1F);
        this.isVertical = isVertical;
        
        this.stipScale = stipScale;
        this.stipMask = stipMask;
    }
    
    @Override
    public void drawLine(IGuiRect start, IGuiRect end, int width, IGuiColor color, float partialTick)
    {
		int argb = color.getRGB();
		
		int x1 = start.getX() + start.getWidth() / 2;
		int y1 = start.getY() + start.getHeight() / 2;
		int x2 = end.getX() + end.getWidth() / 2;
		int y2 = end.getY() + end.getHeight() / 2;
		
		int x3 = x1 + Math.round((x2 - x1) * bias);
		int y3 = y1 + Math.round((y2 - y1) * bias);
		
		if(bias > 0F)
        {
            segment(x1, y1, isVertical ? x1 : x3, isVertical ? y3 : y1, width, argb);
        }
		
		if(isVertical)
        {
            segment(x1, y3, x2, y3, width, argb);
        } else
        {
            segment(x3, y1, x3, y2, width, argb);
        }
		
		if(bias < 1F)
        {
            segment(isVertical ? x2 : x3, isVertical ? y3 : y2, x2, y2, width, argb);
        }
    }
    
    private void segment(int x1, int y1, int x2, int y2, int width, int argb)
    {
        QuestGui.backend().line(x1, y1, x2, y2, width, argb, stipScale, stipMask);
    }
}

package betterquesting.api2.client.gui.resources.lines;

import betterquesting.compat.gui.QuestGui;

import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.resources.colors.IGuiColor;

public class BoxLine implements IGuiLine
{
	private final short pattern;
	private final int scale;
	
	public BoxLine()
	{
		this(1, (short)0xFFFF);
	}
	
	public BoxLine(int stippleScale, short stipplePattern)
	{
		this.pattern = stipplePattern;
		this.scale = stippleScale;
	}
	
    @Override
    public void drawLine(IGuiRect start, IGuiRect end, int width, IGuiColor color, float partialTick)
    {
        int minX = Math.min(start.getX(), end.getX());
        int minY = Math.min(start.getY(), end.getY());
        int maxX = Math.max(start.getX() + start.getWidth(), end.getX() + end.getWidth());
        int maxY = Math.max(start.getY() + start.getHeight(), end.getY() + end.getHeight());
        
		int argb = color.getRGB();
		QuestGui.backend().line(minX, minY, maxX, minY, width, argb, scale, pattern);
		QuestGui.backend().line(maxX, minY, maxX, maxY, width, argb, scale, pattern);
		QuestGui.backend().line(maxX, maxY, minX, maxY, width, argb, scale, pattern);
		QuestGui.backend().line(minX, maxY, minX, minY, width, argb, scale, pattern);
    }
}

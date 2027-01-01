package betterquesting.client.themes.midnight;

import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.resources.colors.IGuiColor;
import betterquesting.api2.client.gui.resources.lines.IGuiLine;
import betterquesting.compat.gui.GuiBackend;
import betterquesting.compat.gui.QuestGui;

/** A line between quests with a soft edge. A light runs along the ones that lead to something to do. */
final class GlowLine implements IGuiLine
{
    private static final short SOLID = (short)0xFFFF;
    private static final double LIGHT = 0.16;
    
    private final boolean running;
    
    GlowLine(boolean running)
    {
        this.running = running;
    }
    
    @Override
    public void drawLine(IGuiRect start, IGuiRect end, int width, IGuiColor color, float partialTick)
    {
        GuiBackend g = QuestGui.backend();
        double x1 = start.getX() + start.getWidth() / 2D;
        double y1 = start.getY() + start.getHeight() / 2D;
        double x2 = end.getX() + end.getWidth() / 2D;
        double y2 = end.getY() + end.getHeight() / 2D;
        int rgb = color.getRGB();
        float alpha = (rgb >>> 24) / 255F;
        g.line(x1, y1, x2, y2, width * 2.5F, Paint.alpha(rgb, alpha * 0.18F), 1, SOLID);
        g.line(x1, y1, x2, y2, Math.max(2F, width * 0.75F), rgb, 1, SOLID);
        if(!running) return;
        double to = Paint.phase(2400) * (1 + LIGHT);
        double from = Math.max(0, to - LIGHT);
        to = Math.min(1, to);
        g.line(x1 + (x2 - x1) * from, y1 + (y2 - y1) * from, x1 + (x2 - x1) * to, y1 + (y2 - y1) * to, width, 0xA0FFFFFF, 1, SOLID);
    }
}

package betterquesting.client.themes.midnight;

import betterquesting.api2.client.gui.misc.PointerGlow;
import betterquesting.compat.gui.GuiBackend;
import betterquesting.compat.gui.QuestGui;

/** The shapes the theme is made of. */
final class Paint
{
    static final int SHINE = 0x22FFFFFF;
    static final int SHADE = 0x48000000;
    private static final int GLINT = 0x30FFFFFF;
    private static final int POOL = 0x049FD8FF;
    private static final int STEP = 3;
    private static final int GLINT_WIDTH = 12;
    private static final float REACH = 48F;
    private static final float LIGHT = 0.28F;
    private static final int POOL_STEP = 4;
    private static final int[] POOL_RINGS = {80, 72, 64, 56, 48, 40, 32, 24, 16};
    
    static void rect(double x, double y, double width, double height, int color)
    {
        if(width > 0 && height > 0 && color >>> 24 != 0) QuestGui.backend().fillRect(x, y, width, height, color);
    }
    
    /** A raised box with cut corners, lit from above. lip is the height of its dark lower edge. */
    static void box(int x, int y, int width, int height, int top, int bottom, int border, int lip)
    {
        if(width < 3 || height < 3)
        {
            rect(x, y, width, height, top);
            return;
        }
        GuiBackend g = QuestGui.backend();
        g.gradientRect(x + 1, y + 1, width - 2, height - 2, top, bottom);
        if(lip > 0)
        {
            rect(x + 1, y + 1, width - 2, 1, SHINE);
            rect(x + 1, y + height - 1 - lip, width - 2, lip, SHADE);
        }
        outline(x, y, width, height, border);
    }
    
    static void outline(int x, int y, int width, int height, int color)
    {
        rect(x + 1, y, width - 2, 1, color);
        rect(x + 1, y + height - 1, width - 2, 1, color);
        rect(x, y + 1, 1, height - 2, color);
        rect(x + width - 1, y + 1, 1, height - 2, color);
    }
    
    /** The light around the pointer and the passing glint, inside a box of the same size. */
    static void light(int x, int y, int width, int height, PointerGlow glow, int color)
    {
        int w = width - 2;
        int h = height - 2;
        if(glow.getLevel() > 0F)
        {
            for(int i = 0; i < w; i += STEP)
            {
                int column = Math.min(STEP, w - i);
                float near = Math.max(0F, 1F - Math.abs(i + column / 2F + 1 - glow.getX()) / REACH);
                rect(x + 1 + i, y + 1, column, h, alpha(color, near * near * glow.getLevel() * LIGHT));
            }
        }
        if(glow.getGlint() < 0F) return;
        int rows = (h + STEP - 1) / STEP;
        int travel = w + GLINT_WIDTH + rows * STEP;
        for(int row = 0; row < rows; row++)
        {
            // Lower rows trail behind, which slants the glint
            double left = glow.getGlint() * travel - GLINT_WIDTH - row * STEP;
            double from = Math.max(0, Math.min(w, left));
            double to = Math.max(0, Math.min(w, left + GLINT_WIDTH));
            rect(x + 1 + from, y + 1 + row * STEP, to - from, Math.min(STEP, h - row * STEP), GLINT);
        }
    }
    
    /** A faint pool of light around the pointer, in stepped rings. */
    static void pool(int x, int y, int width, int height, int mx, int my)
    {
        if(mx < x || my < y || mx >= x + width || my >= y + height) return;
        for(int radius : POOL_RINGS)
        {
            for(int dy = -radius; dy < radius; dy += POOL_STEP)
            {
                double middle = dy + POOL_STEP / 2D;
                double half = Math.ceil(Math.sqrt(Math.max(0, radius * radius - middle * middle)) / POOL_STEP) * POOL_STEP;
                double left = Math.max(mx - half, x + 1);
                double right = Math.min(mx + half, x + width - 1);
                double top = Math.max(my + dy, y + 1);
                double bottom = Math.min(my + dy + POOL_STEP, y + height - 1);
                rect(left, top, right - left, bottom - top, POOL);
            }
        }
    }
    
    /** The color with its alpha replaced, from 0 to 1. */
    static int alpha(int color, float alpha)
    {
        return Math.round(Math.max(0F, Math.min(1F, alpha)) * 255F) << 24 | color & 0xFFFFFF;
    }
    
    static int mix(int from, int to, float amount)
    {
        int mixed = 0;
        for(int shift = 0; shift < 32; shift += 8)
        {
            int a = from >>> shift & 255;
            int b = to >>> shift & 255;
            mixed |= Math.round(a + (b - a) * amount) << shift;
        }
        return mixed;
    }
    
    /** Between 0 and 1, the same for everything drawn at this moment. */
    static float pulse(int periodMillis)
    {
        return (float)(0.5 - Math.cos(phase(periodMillis) * Math.PI * 2) / 2);
    }
    
    static double phase(int periodMillis)
    {
        return System.currentTimeMillis() % periodMillis / (double)periodMillis;
    }
}

package betterquesting.client.themes.midnight;

import betterquesting.api2.client.gui.misc.PointerGlow;
import betterquesting.api2.client.gui.resources.textures.IPointerTexture;

/** Panels, buttons and slots. */
final class BoxTexture extends Drawn implements IPointerTexture
{
    private final int top;
    private final int bottom;
    private final int border;
    private final int lip;
    private int gap = 0;
    private int light = 0;
    private boolean pool = false;
    
    BoxTexture(int top, int bottom, int border, int lip)
    {
        this.top = top;
        this.bottom = bottom;
        this.border = border;
        this.lip = lip;
    }
    
    /** Leaves this much free on the right and below, as the screens set their buttons edge to edge. */
    BoxTexture gap(int gap)
    {
        this.gap = gap;
        return this;
    }
    
    /** The color of the light and of the border under the pointer. */
    BoxTexture light(int color)
    {
        this.light = color;
        return this;
    }
    
    BoxTexture pool()
    {
        this.pool = true;
        return this;
    }
    
    @Override
    void draw(int x, int y, int width, int height, int tint)
    {
        Paint.box(x, y, width - gap, height - gap, top, bottom, border, lip);
    }
    
    @Override
    public void drawTexture(int x, int y, int width, int height, int mx, int my, PointerGlow glow)
    {
        if(width <= 0 || height <= 0) return;
        int w = width - gap;
        int h = height - gap;
        if(glow == null || light == 0)
        {
            draw(x, y, width, height, 0xFFFFFFFF);
            if(pool) Paint.pool(x, y, w, h, mx, my);
            return;
        }
        Paint.box(x, y, w, h, top, bottom, Paint.mix(border, light, glow.getLevel()), lip);
        Paint.light(x, y, w, h, glow, light);
    }
}

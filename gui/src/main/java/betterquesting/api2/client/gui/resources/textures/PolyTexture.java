package betterquesting.api2.client.gui.resources.textures;

import betterquesting.compat.gui.QuestGui;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.resources.colors.GuiColorStatic;
import betterquesting.api2.client.gui.resources.colors.IGuiColor;
import betterquesting.compat.mc.ResourceLocation;

import betterquesting.compat.annotation.Nonnull;

public class PolyTexture implements IGuiTexture
{
    private final IGuiColor defColor;
    private final boolean shadow;
    private final double[] verts;
    
    private int borderSize = 1;
    private IGuiColor borColor = new GuiColorStatic(0xFFFFFFFF);
    
    public PolyTexture(int points, double rotation, boolean shadow, @Nonnull IGuiColor color)
    {
        this.defColor = color;
        this.shadow = shadow;
        
        if(points <= 0) points = 32;
        verts = new double[points * 2]; // XY positions of all outer verticies
        double min = 0.0001D;
        
        // Generate points
        for(int i = 0; i < points; i++)
        {
            double angle = 360D * (i/(double)points);
            double x = -Math.sin(Math.toRadians(angle + rotation));
            double y = -Math.cos(Math.toRadians(angle + rotation));
            min = Math.max(min, Math.max(Math.abs(x), Math.abs(y)));
            
            verts[i * 2] = x;
            verts[i * 2 + 1] = y;
        }
        
        // Fit to 0D - 1D bounds
        for(int i = 0; i < verts.length; i++)
        {
            double x = verts[i];
            x = (x / 2D / min) + 0.5D;
            verts[i] = x;
        }
    }
    
    public PolyTexture(@Nonnull double[] verts, boolean shadow, IGuiColor color)
    {
        this.defColor = color;
        this.shadow = shadow;
        this.verts = new double[verts.length];
        System.arraycopy(verts, 0, this.verts, 0, verts.length);
    }
    
    public IGuiTexture setBorder(int size, IGuiColor color)
    {
        this.borderSize = size;
        this.borColor = color;
        return this;
    }
    
    @Override
    public void drawTexture(int x, int y, int width, int height, float zDepth, float partialTick)
    {
        drawTexture(x, y, width, height, zDepth, partialTick, defColor);
    }
    
    @Override
    public void drawTexture(int x, int y, int width, int height, float zDepth, float partialTick, IGuiColor color)
    {
	    if(width <= 0 || height <= 0) return;
        
        int w = shadow ? width - 2 : width;
        int h = shadow ? height - 2 : height;
        int dx = shadow ? x + 1 : x;
        int dy = shadow ? y + 1 : y;
        int sx = x + 2;
        int sy = y + 2;
        
        int points = verts.length/2;
        double[] xy = new double[verts.length];
        
        if(shadow)
        {
            for(int i = 0; i < points; i++)
            {
                xy[i * 2] = sx + (w * verts[i * 2]);
                xy[i * 2 + 1] = sy + (h * verts[i * 2 + 1]);
            }
            
            QuestGui.backend().fillPolygon(xy.clone(), 0x7F000000);
        }
        
        for(int i = 0; i < points; i++)
        {
            xy[i * 2] = dx + (w * verts[i * 2]);
            xy[i * 2 + 1] = dy + (h * verts[i * 2 + 1]);
        }
        
        QuestGui.backend().fillPolygon(xy.clone(), color.getRGB());
        
        if(borderSize > 0 && borColor != null)
        {
            int argb = borColor.getRGB();
            
            for(int i = 0; i < points; i++)
            {
                int a = i * 2;
                int b = ((i + 1) % points) * 2;
                QuestGui.backend().fillPolygon(new double[]{
                        xy[a], xy[a + 1], xy[b], xy[b + 1],
                        xy[b] + (verts[b] - 0.5D) * -borderSize * 2D, xy[b + 1] + (verts[b + 1] - 0.5D) * -borderSize * 2D,
                        xy[a] + (verts[a] - 0.5D) * -borderSize * 2D, xy[a + 1] + (verts[a + 1] - 0.5D) * -borderSize * 2D}, argb);
            }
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
}

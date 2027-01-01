package betterquesting.client.themes.midnight;

import betterquesting.api2.client.gui.misc.GuiRectangle;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.resources.colors.IGuiColor;
import betterquesting.api2.client.gui.resources.textures.IGuiTexture;
import betterquesting.api2.client.gui.themes.presets.PresetTexture;
import betterquesting.compat.mc.ResourceLocation;

/** A texture made of shapes instead of an image, so it is sharp at every size. */
abstract class Drawn implements IGuiTexture
{
    private static final IGuiRect BOUNDS = new GuiRectangle(0, 0, 16, 16);
    
    /** tint is white unless the texture is colored by what it stands for. */
    abstract void draw(int x, int y, int width, int height, int tint);
    
    @Override
    public void drawTexture(int x, int y, int width, int height, float zDepth, float partialTick)
    {
        if(width > 0 && height > 0) draw(x, y, width, height, 0xFFFFFFFF);
    }
    
    @Override
    public void drawTexture(int x, int y, int width, int height, float zDepth, float partialTick, IGuiColor color)
    {
        if(width > 0 && height > 0) draw(x, y, width, height, color.getRGB());
    }
    
    @Override
    public ResourceLocation getTexture()
    {
        return PresetTexture.TX_SIMPLE;
    }
    
    @Override
    public IGuiRect getBounds()
    {
        return BOUNDS;
    }
}

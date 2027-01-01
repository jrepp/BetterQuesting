package betterquesting.api2.client.gui.resources.textures;

import betterquesting.api2.client.gui.misc.PointerGlow;

/** A texture that reacts to the pointer. Whatever draws textures without knowing of it gets the plain look. */
public interface IPointerTexture extends IGuiTexture
{
    /** The pointer is in the same space as the rectangle. Without a glow there is no control to light up, as with panels. */
    void drawTexture(int x, int y, int width, int height, int mx, int my, PointerGlow glow);
    
    static void draw(IGuiTexture texture, int x, int y, int width, int height, int mx, int my, PointerGlow glow, float partialTick)
    {
        if(texture instanceof IPointerTexture) ((IPointerTexture)texture).drawTexture(x, y, width, height, mx, my, glow);
        else texture.drawTexture(x, y, width, height, 0F, partialTick);
    }
}

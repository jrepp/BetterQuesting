package betterquesting.api2.client.gui.panels.content;

import betterquesting.api.utils.RenderUtils;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.compat.gui.FontRenderer;
import betterquesting.compat.gui.GlStateManager;
import betterquesting.compat.gui.Minecraft;

/** One line of text, centered and as large as fits. */
public class PanelTitle extends PanelGeneric
{
    private static final int LARGEST = 3;
    
    private final String text;
    
    public PanelTitle(IGuiRect rect, String text)
    {
        super(rect, null);
        this.text = text;
    }
    
    private void edge(FontRenderer font, int dx, int dy, int scale)
    {
        GlStateManager.pushMatrix();
        GlStateManager.translate(dx / (double)scale, (dy + (dy > 0 ? 1 : 0)) / (double)scale, 0);
        font.drawString(text, 0, 0, 0xFF0B1024, false);
        GlStateManager.popMatrix();
    }
    
    @Override
    public void drawPanel(int mx, int my, float partialTick)
    {
        IGuiRect rect = getTransform();
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        int width = Math.max(1, RenderUtils.getStringWidth(text, font));
        int scale = Math.max(1, Math.min(LARGEST, Math.min(rect.getWidth() / width, rect.getHeight() / 8)));
        GlStateManager.pushMatrix();
        GlStateManager.translate(rect.getX() + (rect.getWidth() - width * scale) / 2, rect.getY() + (rect.getHeight() - 8 * scale) / 2, 0);
        GlStateManager.scale(scale, scale, 1);
        // A dark edge and some depth, so that it stands out from any picture
        for(int dx = -1; dx <= 1; dx++)
            for(int dy = -1; dy <= 2; dy++) edge(font, dx, dy, scale);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 1D / scale, 0);
        font.drawString(text, 0, 0, 0xFF8FA3C8, false);
        GlStateManager.popMatrix();
        font.drawString(text, 0, 0, 0xFFFFFFFF, false);
        GlStateManager.popMatrix();
    }
}

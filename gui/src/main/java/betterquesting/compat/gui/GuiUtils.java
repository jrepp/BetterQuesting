package betterquesting.compat.gui;

import betterquesting.compat.mc.ResourceLocation;

/** Forge's drawTexturedModalRect: part of the bound 256 x 256 texture, 1:1 in the current matrix. */
public final class GuiUtils
{
    private static ResourceLocation bound;

    public static void bindTexture(ResourceLocation texture)
    {
        bound = texture;
    }

    public static void drawTexturedModalRect(int x, int y, int u, int v, int width, int height, float zLevel)
    {
        if(width <= 0 || height <= 0 || bound == null) return;
        QuestGui.backend().texturedRect(bound, x, y, width, height, u, v, width, height, GlStateManager.getColor());
    }
}

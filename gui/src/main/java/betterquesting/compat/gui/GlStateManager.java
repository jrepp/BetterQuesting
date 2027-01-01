package betterquesting.compat.gui;

/** The matrix and color calls of Minecraft's GlStateManager, passed on to the backend. There is no depth. */
public final class GlStateManager
{
    private static int color = 0xFFFFFFFF;

    public static void pushMatrix()
    {
        QuestGui.backend().pushMatrix();
    }

    public static void popMatrix()
    {
        QuestGui.backend().popMatrix();
    }

    public static void translate(double x, double y, double z)
    {
        QuestGui.backend().translate(x, y);
    }

    public static void scale(double x, double y, double z)
    {
        QuestGui.backend().scale(x, y);
    }

    public static void color(float r, float g, float b)
    {
        color(r, g, b, 1F);
    }

    /** The tint of the textured rectangles that follow. */
    public static void color(float r, float g, float b, float a)
    {
        color = channel(a) << 24 | channel(r) << 16 | channel(g) << 8 | channel(b);
    }

    public static int getColor()
    {
        return color;
    }

    private static int channel(float value)
    {
        return Math.round(Math.max(0F, Math.min(1F, value)) * 255F);
    }
}

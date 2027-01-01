package betterquesting.compat.gui;

/** The parts of Minecraft's MathHelper that core's has not. */
public final class MathHelper
{
    public static int clamp(int num, int min, int max)
    {
        return num < min ? min : Math.min(num, max);
    }

    public static float clamp(float num, float min, float max)
    {
        return num < min ? min : Math.min(num, max);
    }

    public static double clamp(double num, double min, double max)
    {
        return num < min ? min : Math.min(num, max);
    }

    public static int floor(float value)
    {
        int i = (int)value;
        return value < i ? i - 1 : i;
    }

    public static int floor(double value)
    {
        int i = (int)value;
        return value < i ? i - 1 : i;
    }
}

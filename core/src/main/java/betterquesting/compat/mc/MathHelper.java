package betterquesting.compat.mc;

public class MathHelper
{
    public static int clamp(int num, int min, int max)
    {
        return num < min ? min : Math.min(num, max);
    }
}

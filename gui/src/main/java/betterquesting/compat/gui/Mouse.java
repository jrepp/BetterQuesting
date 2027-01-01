package betterquesting.compat.gui;

/** Which buttons are held, as the screen was told. */
public final class Mouse
{
    private static final boolean[] DOWN = new boolean[3];

    public static boolean isButtonDown(int button)
    {
        return button >= 0 && button < 3 && DOWN[button];
    }

    static void set(int button, boolean down)
    {
        DOWN[button] = down;
    }

    static void clear()
    {
        java.util.Arrays.fill(DOWN, false);
    }
}

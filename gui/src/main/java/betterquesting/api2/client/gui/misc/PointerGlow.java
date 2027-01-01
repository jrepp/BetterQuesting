package betterquesting.api2.client.gui.misc;

/** How strongly a control is lit by the pointer, and the glint that passes once when the pointer arrives. */
public final class PointerGlow
{
    private static final float FADE_IN = 120F;
    private static final float FADE_OUT = 220F;
    private static final float GLINT = 420F;
    
    private boolean hovered = false;
    private boolean moved = false;
    private long changed;
    private float from = 0F;
    private float level = 0F;
    private float glint = -1F;
    private int x;
    
    /** Once a frame. mx is where the pointer is, from the left of the control. */
    public void update(boolean hover, int mx, long now)
    {
        if(hover) x = mx;
        if(hover != hovered)
        {
            hovered = hover;
            moved = true;
            changed = now;
            from = level;
        }
        if(!moved) return;
        float time = now - changed;
        float fade = Math.min(1F, time / (hovered ? FADE_IN : FADE_OUT));
        level = from + ((hovered ? 1F : 0F) - from) * fade;
        glint = hovered && time < GLINT ? time / GLINT : -1F;
    }
    
    /** From 0 to 1. */
    public float getLevel()
    {
        return level;
    }
    
    /** From 0 to 1 while it passes, otherwise negative. */
    public float getGlint()
    {
        return glint;
    }
    
    /** Where the light is, from the left of the control. It stays there while it fades. */
    public int getX()
    {
        return x;
    }
}

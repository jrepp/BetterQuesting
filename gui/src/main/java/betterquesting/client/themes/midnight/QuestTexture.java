package betterquesting.client.themes.midnight;

/** The frame of a quest in the color of its state. Main quests have points on all sides. */
final class QuestTexture extends Drawn
{
    private final boolean main;
    private final boolean glowing;
    
    QuestTexture(boolean main, boolean glowing)
    {
        this.main = main;
        this.glowing = glowing;
    }
    
    @Override
    void draw(int x, int y, int width, int height, int tint)
    {
        if(glowing)
        {
            float pulse = Paint.pulse(2400);
            Paint.rect(x - 2, y, width + 4, height, Paint.alpha(tint, 0.10F + 0.10F * pulse));
            Paint.rect(x, y - 2, width, height + 4, Paint.alpha(tint, 0.10F + 0.10F * pulse));
        }
        if(main)
        {
            int cx = x + width / 2;
            int cy = y + height / 2;
            for(int i = 0; i < 2; i++)
            {
                int half = 2 + i * 2;
                Paint.rect(cx - half, y + i, half * 2, 1, tint);
                Paint.rect(cx - half, y + height - 1 - i, half * 2, 1, tint);
                Paint.rect(x + i, cy - half, 1, half * 2, tint);
                Paint.rect(x + width - 1 - i, cy - half, 1, half * 2, tint);
            }
            x += 2;
            y += 2;
            width -= 4;
            height -= 4;
        } else
        {
            x += 1;
            y += 1;
            width -= 2;
            height -= 2;
        }
        int dark = Paint.mix(0xFF0B1117, tint | 0xFF000000, 0.12F);
        int lit = Paint.mix(0xFF1E2C3A, tint | 0xFF000000, main ? 0.42F : 0.28F);
        Paint.box(x, y, width, height, tint, tint, tint, 0);
        Paint.box(x + 1, y + 1, width - 2, height - 2, lit, dark, 0xFF0B1117, 0);
        Paint.rect(x + 2, y + 2, width - 4, 1, Paint.SHINE);
    }
}

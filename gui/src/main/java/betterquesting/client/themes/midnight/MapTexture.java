package betterquesting.client.themes.midnight;

/** Behind the quests of a chapter: a dark sheet with a faint grid of dots. */
final class MapTexture extends Drawn
{
    private static final int STEP = 24;
    
    @Override
    void draw(int x, int y, int width, int height, int tint)
    {
        Paint.box(x, y, width, height, 0xFF0D151D, 0xFF101C26, Midnight.BORDER, 0);
        for(int dx = STEP / 2; dx < width - 1; dx += STEP)
            for(int dy = STEP / 2; dy < height - 1; dy += STEP) Paint.rect(x + dx, y + dy, 1, 1, 0x1EFFFFFF);
        Paint.rect(x + 1, y + 1, width - 2, 2, 0x40000000);
    }
}

package betterquesting.client.themes.midnight;

/** What is drawn over the icon of a quest, so that its state does not depend on telling colors apart. */
final class QuestMark extends Drawn
{
    enum Kind { HOVER, LOCKED, REWARD, DONE }
    
    private final Kind kind;
    
    QuestMark(Kind kind)
    {
        this.kind = kind;
    }
    
    @Override
    void draw(int x, int y, int width, int height, int tint)
    {
        if(kind == Kind.HOVER)
        {
            Paint.rect(x + 2, y + 2, width - 4, height - 4, 0x30FFFFFF);
            Paint.outline(x, y, width, height, 0xFFFFFFFF);
            return;
        }
        if(kind == Kind.LOCKED)
        {
            Paint.rect(x + 3, y + 3, width - 6, height - 6, 0xA00B1117);
            return;
        }
        int size = Math.max(7, Math.min(width, height) / 3);
        int left = x + width - size;
        int top = kind == Kind.REWARD ? y : y + height - size;
        int color = kind == Kind.REWARD ? Midnight.GOLD : Midnight.ACCENT;
        Paint.box(left, top, size, size, color, color, 0xFF0B1117, 0);
        double dot = size / 7D;
        if(kind == Kind.REWARD)
        {
            Paint.rect(left + 3 * dot, top + 1.5 * dot, dot, 2.5 * dot, 0xFF0B1117);
            Paint.rect(left + 3 * dot, top + 4.7 * dot, dot, dot, 0xFF0B1117);
        } else
        {
            double[][] tick = {{1.5, 3.2}, {2.3, 4}, {3.1, 3.2}, {3.9, 2.4}, {4.7, 1.6}};
            for(double[] at : tick) Paint.rect(left + at[0] * dot, top + at[1] * dot, dot, 1.4 * dot, 0xFF0B1117);
        }
    }
}

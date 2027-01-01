package betterquesting.client.themes.midnight;

import betterquesting.compat.gui.QuestGui;

/** The home picture: dusk over the hills, and a quest map in the sky that leads from a camp to a far tower. */
final class SceneTexture extends Drawn
{
    /** x and y from 0 to 1, and how far along: 0 locked, 1 open, 2 done. */
    private static final double[][] QUESTS = {
            {0.13, 0.62, 2}, {0.22, 0.48, 2}, {0.25, 0.68, 2}, {0.35, 0.58, 2}, {0.46, 0.66, 2},
            {0.56, 0.56, 1}, {0.64, 0.68, 1}, {0.70, 0.48, 0}, {0.78, 0.60, 0},
    };
    private static final int[][] LINKS = {{0, 1}, {0, 2}, {1, 3}, {2, 3}, {3, 4}, {4, 5}, {4, 6}, {5, 7}, {6, 8}, {7, 8}};
    private static final int[] COLORS = {0xFF9AA3C7, Midnight.INFO, Midnight.ACCENT};
    private static final int DARK = 0xFF0A0F1E;
    private static final int FIRE = 0xFFFFB347;
    private static final int STARS = 80;
    
    private int x;
    private int y;
    private int width;
    private int height;
    /** The size of one pixel of the picture. */
    private int unit;
    
    @Override
    void draw(int x, int y, int width, int height, int tint)
    {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.unit = Math.max(1, Math.round(height / 180F));
        
        sky();
        moon(0.87, 0.24);
        clouds();
        ridge(0.34, 0.09, 0.9, 3, 0xFF59507F, 0xFF4A4672, 0);
        ridge(0.24, 0.07, 1.3, 11, 0xFF35406A, 0xFF2A3358, 23);
        tower(0.90);
        map();
        ridge(0.13, 0.05, 1.7, 23, 0xFF1A2444, 0xFF121A33, 15);
        camp(0.11);
        ridge(0.05, 0.035, 2.3, 41, 0xFF0D1428, DARK, 0);
        Paint.outline(x, y, width, height, Midnight.BORDER);
    }
    
    private void sky()
    {
        int upper = (int)(height * 0.5);
        int lower = (int)(height * 0.3);
        QuestGui.backend().gradientRect(x, y, width, upper, 0xFF0C1230, 0xFF343A70);
        QuestGui.backend().gradientRect(x, y + upper, width, lower, 0xFF343A70, 0xFFE58F7B);
        Paint.rect(x, y + upper + lower, width, height - upper - lower, 0xFFE58F7B);
        for(int i = 0; i < STARS; i++)
        {
            double down = random(i, 2);
            double twinkle = 0.5 + 0.5 * Math.sin(Paint.phase(4000) * Math.PI * 2 + i * 1.7);
            int size = i % 11 == 0 ? unit * 2 : unit;
            // Fewer towards the light of the horizon
            Paint.rect(x + 2 + random(i, 1) * (width - 6), y + 2 + down * height * 0.5, size, size,
                    Paint.alpha(0xFFF4DD, (float)((1 - down * 0.8) * (0.35 + 0.5 * twinkle))));
        }
    }
    
    private void moon(double atX, double atY)
    {
        int radius = Math.max(8, (int)(height * 0.085 / unit)) * unit;
        int cx = x + (int)(atX * width);
        int cy = y + (int)(atY * height);
        for(int ring = 4; ring > 0; ring--) disc(cx, cy, radius + ring * 4 * unit, 0x0CFFE9C0);
        disc(cx, cy, radius, 0xFFFFF0CF);
        disc(cx - radius / 3, cy - radius / 4, radius / 4, 0xFFEBD3A8);
        disc(cx + radius / 3, cy + radius / 3, radius / 5, 0xFFEBD3A8);
        disc(cx + radius / 5, cy - radius / 2, radius / 7, 0xFFEBD3A8);
    }
    
    private void disc(int cx, int cy, int radius, int color)
    {
        for(int dy = -radius; dy < radius; dy += unit)
        {
            double middle = dy + unit / 2D;
            int half = (int)(Math.sqrt(Math.max(0, radius * radius - middle * middle)) / unit) * unit;
            Paint.rect(cx - half, cy + dy, half * 2, unit, color);
        }
    }
    
    private void clouds()
    {
        for(int i = 0; i < 6; i++)
        {
            int length = (int)(width * (0.14 + 0.12 * random(i, 5)));
            double drift = (random(i, 6) + Paint.phase(240000 + i * 30000)) % 1;
            int left = (int)(drift * (width + length)) - length;
            int top = (int)(height * (0.40 + 0.06 * i));
            int color = Paint.alpha(0xFFC9C0, 0.10F + 0.03F * i);
            strip(left, top, length, 2 * unit, color);
            strip(left + length / 5, top - 2 * unit, length / 2, 2 * unit, color);
        }
    }
    
    /** A bar that is cut off at the sides of the picture. */
    private void strip(int left, int top, int length, int thick, int color)
    {
        int from = Math.max(1, left);
        int to = Math.min(width - 1, left + length);
        Paint.rect(x + from, y + top, to - from, thick, color);
    }
    
    private void map()
    {
        for(int[] link : LINKS)
        {
            double[] a = QUESTS[link[0]];
            double[] b = QUESTS[link[1]];
            link(a[0], a[1], b[0], b[1], COLORS[(int)Math.min(a[2], b[2])]);
        }
        link(QUESTS[8][0], QUESTS[8][1], 0.90, 0.50, COLORS[0]);
        int size = 10 * unit;
        for(double[] quest : QUESTS)
        {
            int color = COLORS[(int)quest[2]];
            int qx = x + (int)(quest[0] * width) - size / 2;
            int qy = y + (int)(quest[1] * height) - size / 2;
            if(quest[2] == 1)
            {
                float pulse = Paint.pulse(2400);
                for(int ring = 1; ring < 4; ring++) Paint.rect(qx - ring, qy - ring, size + 2 * ring, size + 2 * ring, Paint.alpha(color, 0.06F + 0.10F * pulse));
            }
            Paint.box(qx, qy, size, size, Paint.mix(0xFF1B2347, color, 0.35F), 0xFF141B38, color, 0);
            if(quest[2] > 0) Paint.rect(qx + 3 * unit, qy + 3 * unit, 4 * unit, 4 * unit, quest[2] == 2 ? color : Paint.alpha(color, 0.45F));
        }
    }
    
    private void link(double fromX, double fromY, double toX, double toY, int color)
    {
        QuestGui.backend().line(x + fromX * width, y + fromY * height, x + toX * width, y + toY * height, 6F * unit, Paint.alpha(color, 0.18F), 1, (short)-1);
        QuestGui.backend().line(x + fromX * width, y + fromY * height, x + toX * width, y + toY * height, 2F * unit, Paint.alpha(color, 0.9F), 1, (short)-1);
    }
    
    /** The top of a ridge above the bottom of the picture. base and swing are parts of the height. */
    private int ridgeAt(double at, double base, double swing, double waves, int seed)
    {
        double angle = at * waves * Math.PI * 2;
        double wave = Math.sin(angle + seed) * 0.6 + Math.sin(angle * 2.7 + seed * 2) * 0.3 + Math.sin(angle * 6.1 + seed * 3) * 0.1;
        return (int)Math.round(height * (base + swing * wave) / (2 * unit)) * 2 * unit;
    }
    
    private void ridge(double base, double swing, double waves, int seed, int lit, int color, int trees)
    {
        int step = 4 * unit;
        for(int i = 0; i * step < width; i++)
        {
            int top = ridgeAt(i * step / (double)width, base, swing, waves, seed);
            int column = Math.min(step, width - i * step);
            Paint.rect(x + i * step, y + height - top, column, top, color);
            Paint.rect(x + i * step, y + height - top, column, 2 * unit, lit);
        }
        for(int i = 0; i < trees; i++)
        {
            double at = (i + 0.2 + 0.6 * random(i, seed)) / trees;
            int top = ridgeAt(at, base, swing, waves, seed);
            pine(x + (int)(at * width), y + height - top + unit, 3 + (int)(random(i, seed + 1) * 3), lit, color);
        }
    }
    
    private void pine(int cx, int ground, int tiers, int lit, int color)
    {
        if(cx - 5 * unit < x || cx + 5 * unit > x + width) return;
        Paint.rect(cx - unit, ground - 2 * unit, 2 * unit, 2 * unit, color);
        for(int tier = 0; tier < tiers; tier++)
        {
            int half = Math.max(1, tiers - tier) * unit;
            int top = ground - (tier + 1) * 3 * unit - unit;
            Paint.rect(cx - half, top, half * 2, 3 * unit, color);
            Paint.rect(cx, top, half, unit, lit);
        }
        Paint.rect(cx - unit / 2D, ground - tiers * 3 * unit - 3 * unit, unit, 2 * unit, color);
    }
    
    private void tower(double at)
    {
        int cx = x + (int)(at * width);
        int ground = y + height - (int)(height * 0.18);
        int wide = 7 * unit;
        int top = y + (int)(height * 0.52);
        for(int ring = 1; ring < 6; ring++) Paint.rect(cx - ring * 2 * unit, y + 1, ring * 4 * unit, top - y - 4 * unit, Paint.alpha(0xB9E6FF, 0.035F + 0.02F * Paint.pulse(5200)));
        Paint.rect(cx - wide, top, wide * 2, ground - top, 0xFF262C52);
        Paint.rect(cx + 2 * unit, top, wide - 2 * unit, ground - top, 0xFF1D2344);
        Paint.rect(cx - wide - 2 * unit, top - 4 * unit, wide * 2 + 4 * unit, 5 * unit, 0xFF30375F);
        for(int i = 0; i < 3; i++) Paint.rect(cx - wide - 2 * unit + i * 7 * unit, top - 7 * unit, 4 * unit, 3 * unit, 0xFF30375F);
        Paint.rect(cx - 2 * unit, top + 6 * unit, 4 * unit, 6 * unit, FIRE);
        Paint.rect(cx - 2 * unit, top + 6 * unit, 4 * unit, 2 * unit, 0xFFFFD98A);
        Paint.rect(cx - 5 * unit, top + 20 * unit, 2 * unit, 3 * unit, FIRE);
        Paint.rect(cx + 3 * unit, top + 28 * unit, 2 * unit, 3 * unit, FIRE);
    }
    
    /** A tent and a fire, standing on the second nearest ridge. */
    private void camp(double at)
    {
        int cx = x + (int)(at * width);
        int ground = y + height - ridgeAt(at, 0.13, 0.05, 1.7, 23) + 2 * unit;
        float flicker = (float)(0.5 + 0.5 * Math.sin(Paint.phase(900) * Math.PI * 2) * Math.sin(Paint.phase(700) * Math.PI * 2));
        int fire = cx + 15 * unit;
        for(int ring = 4; ring > 0; ring--) disc(fire, ground - 3 * unit, ring * 5 * unit, Paint.alpha(FIRE, 0.05F + 0.02F * flicker));
        for(int row = 0; row < 6; row++)
        {
            int half = (row + 1) * 3 * unit / 2;
            int top = ground - (6 - row) * 2 * unit;
            Paint.rect(cx - half, top, half * 2, 2 * unit, 0xFFC4574F);
            Paint.rect(cx - half, top, half, 2 * unit, 0xFF98404A);
            if(row > 2) Paint.rect(cx, top, (row - 2) * unit, 2 * unit, 0xFFFFC98A);
        }
        Paint.rect(fire - 4 * unit, ground - 2 * unit, 8 * unit, 2 * unit, 0xFF4A3040);
        int flame = (5 + Math.round(3 * flicker)) * unit;
        Paint.rect(fire - 2 * unit, ground - 2 * unit - flame + 2 * unit, 4 * unit, flame - 2 * unit, 0xFFFF7F3F);
        Paint.rect(fire - unit, ground - 2 * unit - flame, 2 * unit, flame, FIRE);
        Paint.rect(fire - unit, ground - 4 * unit, 2 * unit, 2 * unit, 0xFFFFF0B0);
    }
    
    private static double random(int i, int salt)
    {
        long mixed = (i * 31L + salt) * 0x9E3779B97F4A7C15L;
        mixed = (mixed ^ mixed >>> 29) * 0xBF58476D1CE4E5B9L;
        return (mixed >>> 40) / (double)(1 << 24);
    }
}

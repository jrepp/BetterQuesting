package betterquesting.gui;

import betterquesting.compat.gui.ItemNames;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Paints the frame as well, at GUI scale 2, with the real textures. Items are stand-ins: there is no game here. */
final class Java2DBackend extends RecordingBackend
{
    private static final int SCALE = 2;
    private static final int[] CODES = {0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

    private final Map<String, BufferedImage> textures = new HashMap<>();
    private final Map<String, BufferedImage> tinted = new HashMap<>();
    private BufferedImage image;
    private Graphics2D g;

    Java2DBackend(int width, int height)
    {
        super(width, height);
    }

    void screenshot(File file, int mx, int my)
    {
        image = new BufferedImage(width * SCALE, height * SCALE, BufferedImage.TYPE_INT_RGB);
        g = image.createGraphics();
        // What the world behind the GUI would be
        g.setColor(new Color(0x30, 0x48, 0x30));
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        frame(mx, my);
        g.dispose();
        g = null;
        try
        {
            file.getParentFile().mkdirs();
            ImageIO.write(image, "png", file);
        } catch(IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    /** A graphics in the current matrix and clip, or null between screenshots. */
    private Graphics2D local()
    {
        if(g == null) return null;
        Graphics2D copy = (Graphics2D)g.create();
        copy.scale(SCALE, SCALE);
        if(!clips.isEmpty()) copy.clip(clips.peek());
        copy.transform(matrix);
        return copy;
    }

    private Point2D device(double x, double y)
    {
        Point2D p = matrix.transform(new Point2D.Double(x, y), null);
        return new Point2D.Double(p.getX() * SCALE, p.getY() * SCALE);
    }

    private void paint(Rectangle2D shape, Color color)
    {
        Graphics2D l = local();
        if(l == null) return;
        l.setColor(color);
        l.fill(shape);
        l.dispose();
    }

    @Override
    public void fillRect(double x, double y, double w, double h, int argb)
    {
        super.fillRect(x, y, w, h, argb);
        paint(new Rectangle2D.Double(x, y, w, h), new Color(argb, true));
    }

    @Override
    public void gradientRect(double x, double y, double w, double h, int top, int bottom)
    {
        super.gradientRect(x, y, w, h, top, bottom);
        Graphics2D l = local();
        if(l == null) return;
        l.setPaint(new GradientPaint((float)x, (float)y, new Color(top, true), (float)x, (float)(y + h), new Color(bottom, true)));
        l.fill(new Rectangle2D.Double(x, y, w, h));
        l.dispose();
    }

    @Override
    public void highlightRect(double x, double y, double w, double h, int argb)
    {
        super.highlightRect(x, y, w, h, argb);
        paint(new Rectangle2D.Double(x, y, w, h), new Color(argb & 0xFFFFFF | 0x60000000, true));
    }

    @Override
    public void fillPolygon(double[] xy, int argb)
    {
        super.fillPolygon(xy, argb);
        Graphics2D l = local();
        if(l == null) return;
        Path2D path = new Path2D.Double();
        path.moveTo(xy[0], xy[1]);
        for(int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
        path.closePath();
        l.setColor(new Color(argb, true));
        l.fill(path);
        l.dispose();
    }

    @Override
    public void line(double x1, double y1, double x2, double y2, float lineWidth, int argb, int factor, short pattern)
    {
        super.line(x1, y1, x2, y2, lineWidth, argb, factor, pattern);
        if(g == null) return;
        Graphics2D l = (Graphics2D)g.create();
        if(!clips.isEmpty())
        {
            Graphics2D clip = l;
            clip.scale(SCALE, SCALE);
            clip.clip(clips.peek());
            clip.setTransform(new AffineTransform());
        }
        Point2D a = device(x1, y1);
        Point2D b = device(x2, y2);
        l.setColor(new Color(argb, true));
        double length = a.distance(b);
        int step = Math.max(1, factor);
        l.setStroke(new BasicStroke(lineWidth, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        for(int from = 0; from < length; from += step)
        {
            if((pattern >> (from / step % 16) & 1) == 0) continue;
            double t0 = from / length;
            double t1 = Math.min(length, from + step) / length;
            l.draw(new java.awt.geom.Line2D.Double(a.getX() + (b.getX() - a.getX()) * t0, a.getY() + (b.getY() - a.getY()) * t0,
                    a.getX() + (b.getX() - a.getX()) * t1, a.getY() + (b.getY() - a.getY()) * t1));
        }
        l.dispose();
    }

    BufferedImage texture(String name)
    {
        return textures.computeIfAbsent(name, key -> {
            int split = key.indexOf(':');
            String path = "/assets/" + key.substring(0, split) + "/" + key.substring(split + 1);
            try(InputStream in = Java2DBackend.class.getResourceAsStream(path))
            {
                if(in == null) return null;
                return ImageIO.read(in);
            } catch(IOException e)
            {
                throw new UncheckedIOException(e);
            }
        });
    }

    private BufferedImage tinted(String name, int tint)
    {
        BufferedImage source = texture(name);
        if(source == null || tint == -1) return source;
        return tinted.computeIfAbsent(name + tint, key -> {
            BufferedImage out = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for(int x = 0; x < source.getWidth(); x++)
            {
                for(int y = 0; y < source.getHeight(); y++)
                {
                    int c = source.getRGB(x, y);
                    int result = 0;
                    for(int shift = 0; shift < 32; shift += 8)
                    {
                        result |= ((c >>> shift & 255) * (tint >>> shift & 255) / 255) << shift;
                    }
                    out.setRGB(x, y, result);
                }
            }
            return out;
        });
    }

    @Override
    public void texturedRect(ResourceLocation name, double x, double y, double w, double h,
                             double u, double v, double uw, double vh, int tint)
    {
        super.texturedRect(name, x, y, w, h, u, v, uw, vh, tint);
        Graphics2D l = local();
        if(l == null) return;
        BufferedImage source = tinted(name.toString(), tint);
        if(source != null)
        {
            double px = source.getWidth() / 256D;
            double py = source.getHeight() / 256D;
            l.translate(x, y);
            l.scale(w / (uw * px), h / (vh * py));
            l.clip(new Rectangle2D.Double(0, 0, uw * px, vh * py));
            l.drawImage(source, AffineTransform.getTranslateInstance(-u * px, -v * py), null);
        }
        l.dispose();
    }

    /** A colored tile with the initials of the item. */
    @Override
    public void item(ItemStack stack, int x, int y, int tint)
    {
        super.item(stack, x, y, tint);
        tile(ItemNames.getId(stack), x, y, 16, 16, tint);
    }

    @Override
    public void fluid(String fluid, int x, int y, int w, int h, int tint)
    {
        super.fluid(fluid, x, y, w, h, tint);
        tile(fluid, x, y, w, h, tint);
    }

    @Override
    public void playerHead(UUID player, int x, int y, int w, int h)
    {
        super.playerHead(player, x, y, w, h);
        paint(new Rectangle2D.Double(x, y, w, h), new Color(0xC09070));
        paint(new Rectangle2D.Double(x, y, w, h / 4D), new Color(0x503018));
        paint(new Rectangle2D.Double(x + w / 8D, y + h / 2D, w / 4D, h / 8D), Color.WHITE);
        paint(new Rectangle2D.Double(x + w * 5 / 8D, y + h / 2D, w / 4D, h / 8D), Color.WHITE);
    }

    private void tile(String id, int x, int y, int w, int h, int tint)
    {
        String path = id.substring(id.indexOf(':') + 1);
        Color color = Color.getHSBColor((path.hashCode() & 0xFFFF) / 65535F, 0.55F, 0.75F);
        color = new Color(color.getRed() * (tint >> 16 & 255) / 255, color.getGreen() * (tint >> 8 & 255) / 255, color.getBlue() * (tint & 255) / 255);
        paint(new Rectangle2D.Double(x + 1, y + 1, w - 2, h - 2), color);
        String[] words = path.split("_");
        String initials = words.length > 1 ? "" + words[0].charAt(0) + words[1].charAt(0) : path.substring(0, Math.min(2, path.length()));
        glyphs(initials.toUpperCase(), x + (w - BitmapFont.width(initials.toUpperCase())) / 2F + 1, y + (h - 7) / 2F, 0xFF000000);
    }

    @Override
    public void text(String text, float x, float y, int argb, boolean shadow)
    {
        super.text(text, x, y, argb, shadow);
        if(shadow) glyphs(text, x + 1, y + 1, argb & 0xFF000000 | (argb & 0xFCFCFC) >> 2);
        glyphs(text, x, y, argb);
    }

    private void glyphs(String text, float x, float y, int argb)
    {
        Graphics2D l = local();
        if(l == null) return;
        int color = argb;
        boolean bold = false;
        boolean underline = false;
        double at = x;
        for(int i = 0; i < text.length(); i++)
        {
            char c = text.charAt(i);
            if(c == '\u00a7' && i + 1 < text.length())
            {
                char code = Character.toLowerCase(text.charAt(++i));
                int index = "0123456789abcdef".indexOf(code);
                if(index >= 0 || code == 'r')
                {
                    // Keeps a shadow dark
                    color = index < 0 ? argb : argb & 0xFF000000 | CODES[index];
                    bold = false;
                    underline = false;
                } else if(code == 'l') bold = true;
                else if(code == 'n') underline = true;
                continue;
            }
            if(c == '\n') continue;
            l.setColor(new Color(color, true));
            int[] columns = c == ' ' ? new int[0] : BitmapFont.columns(c);
            for(int col = 0; col < columns.length; col++)
            {
                for(int row = 0; row < 8; row++)
                {
                    if((columns[col] >> row & 1) != 0) l.fill(new Rectangle2D.Double(at + col, y + row, bold ? 2 : 1, 1));
                }
            }
            int advance = BitmapFont.advance(c) + (bold ? 1 : 0);
            if(underline) l.fill(new Rectangle2D.Double(at, y + 8, advance, 1));
            at += advance;
        }
        l.dispose();
    }
}

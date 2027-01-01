package betterquesting.gui;

import betterquesting.compat.gui.GuiBackend;
import betterquesting.compat.gui.GuiScreen;
import betterquesting.compat.gui.ItemNames;
import betterquesting.compat.gui.LangFile;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.ResourceLocation;

import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Keeps what was drawn, in screen coordinates and after clipping, and stands in for the rest of the game. */
class RecordingBackend implements GuiBackend
{
    static final class Op
    {
        final String kind;
        final String what;
        final Rectangle2D area;
        final int argb;

        Op(String kind, String what, Rectangle2D area, int argb)
        {
            this.kind = kind;
            this.what = what;
            this.area = area;
            this.argb = argb;
        }

        double centerX() { return area.getCenterX(); }
        double centerY() { return area.getCenterY(); }

        @Override
        public String toString()
        {
            return kind + " " + what + " " + area;
        }
    }

    final int width;
    final int height;
    final List<Op> ops = new ArrayList<>();
    final Set<String> images = new LinkedHashSet<>();
    final Set<String> missingKeys = new LinkedHashSet<>();
    final List<String> sounds = new ArrayList<>();
    final LangFile lang = LangFile.bundled("en_US");
    protected AffineTransform matrix = new AffineTransform();
    private final Deque<AffineTransform> matrices = new ArrayDeque<>();
    protected final Deque<Rectangle2D> clips = new ArrayDeque<>();
    private GuiScreen screen;
    private String clipboard = "";
    boolean shift;

    RecordingBackend(int width, int height)
    {
        this.width = width;
        this.height = height;
        // Keys that belong to Minecraft itself
        lang.put("gui.back", "Back");
        lang.put("gui.done", "Done");
        lang.put("gui.yes", "Yes");
        lang.put("gui.no", "No");
    }

    /** One frame with the pointer at mx, my. */
    void frame(int mx, int my)
    {
        ops.clear();
        matrix = new AffineTransform();
        clips.clear();
        screen.draw(mx, my, 0F);
        if(!matrices.isEmpty() || !clips.isEmpty()) throw new AssertionError("Unbalanced matrix or clip stack");
    }

    private Rectangle2D record(String kind, String what, double x, double y, double w, double h, int argb)
    {
        Rectangle2D area = matrix.createTransformedShape(new Rectangle2D.Double(x, y, w, h)).getBounds2D();
        if(!clips.isEmpty()) area = area.createIntersection(clips.peek());
        if(area.getWidth() > 0 && area.getHeight() > 0) ops.add(new Op(kind, what, area, argb));
        return area;
    }

    @Override public void pushMatrix() { matrices.push(new AffineTransform(matrix)); }
    @Override public void popMatrix() { matrix = matrices.pop(); }
    @Override public void translate(double x, double y) { matrix.translate(x, y); }
    @Override public void scale(double x, double y) { matrix.scale(x, y); }

    @Override
    public void fillRect(double x, double y, double w, double h, int argb)
    {
        record("fill", "", x, y, w, h, argb);
    }

    @Override
    public void gradientRect(double x, double y, double w, double h, int top, int bottom)
    {
        record("gradient", "", x, y, w, h, top);
    }

    @Override
    public void fillPolygon(double[] xy, int argb)
    {
        record("polygon", "", xy[0], xy[1], 1, 1, argb);
    }

    @Override
    public void line(double x1, double y1, double x2, double y2, float lineWidth, int argb, int stippleFactor, short pattern)
    {
        record("line", "", Math.min(x1, x2), Math.min(y1, y2), Math.max(1, Math.abs(x2 - x1)), Math.max(1, Math.abs(y2 - y1)), argb);
    }

    @Override
    public void highlightRect(double x, double y, double w, double h, int argb)
    {
        record("highlight", "", x, y, w, h, argb);
    }

    @Override
    public void texturedRect(ResourceLocation image, double x, double y, double w, double h,
                             double u, double v, double uw, double vh, int tint)
    {
        images.add(image.toString());
        record("image", image.toString(), x, y, w, h, tint);
    }

    @Override
    public void item(ItemStack stack, int x, int y, int tint)
    {
        record("item", ItemNames.getId(stack), x, y, 16, 16, tint);
    }

    @Override
    public void fluid(String fluid, int x, int y, int w, int h, int tint)
    {
        record("fluid", fluid, x, y, w, h, tint);
    }

    @Override
    public void playerHead(UUID player, int x, int y, int w, int h)
    {
        record("head", player.toString(), x, y, w, h, -1);
    }

    @Override
    public void text(String text, float x, float y, int argb, boolean shadow)
    {
        record("text", text, x, y, textWidth(text), 8, argb);
    }

    @Override public int textWidth(String text) { return BitmapFont.width(text); }
    @Override public int lineHeight() { return 9; }

    @Override
    public String itemName(ItemStack stack)
    {
        String id = ItemNames.getId(stack);
        StringBuilder name = new StringBuilder();
        for(String word : id.substring(id.indexOf(':') + 1).split("_"))
        {
            if(name.length() > 0) name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }

    @Override
    public void pushClip(double x, double y, double w, double h)
    {
        Rectangle2D area = matrix.createTransformedShape(new Rectangle2D.Double(x, y, Math.max(0, w), Math.max(0, h))).getBounds2D();
        clips.push(clips.isEmpty() ? area : area.createIntersection(clips.peek()));
    }

    @Override public void popClip() { clips.pop(); }
    @Override public void playSound(String sound) { sounds.add(sound); }

    @Override
    public String translate(String key, Object... args)
    {
        String text = lang.translate(key, args);
        // Quest texts are plain text that goes through translation, as in the original
        if(text == null && key.matches("[a-z_0-9]+(\\.[a-z_0-9]+)+")) missingKeys.add(key);
        return text;
    }

    @Override
    public void openScreen(GuiScreen next)
    {
        screen = next;
        if(next != null) next.init(width, height);
    }

    @Override public GuiScreen currentScreen() { return screen; }
    @Override public String getClipboard() { return clipboard; }
    @Override public void setClipboard(String text) { clipboard = text; }
    @Override public boolean isShiftDown() { return shift; }
    @Override public boolean isCtrlDown() { return false; }
    @Override public boolean isAltDown() { return false; }
}

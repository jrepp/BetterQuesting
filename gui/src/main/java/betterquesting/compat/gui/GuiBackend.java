package betterquesting.compat.gui;

import betterquesting.api.utils.BigItemStack;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Everything the screens need from the game that shows them.
 * <p>
 * Coordinates are GUI pixels in the space of the current matrix, y downwards. Colors are 0xAARRGGBB and are always
 * alpha blended over what is already drawn; an alpha of 0 draws nothing. Calls are painted in order, there is no depth.
 */
public interface GuiBackend
{
    // === Matrix ===
    void pushMatrix();
    void popMatrix();
    void translate(double x, double y);
    void scale(double x, double y);

    // === Shapes ===
    void fillRect(double x, double y, double width, double height, int argb);
    void gradientRect(double x, double y, double width, double height, int topArgb, int bottomArgb);
    /** A filled convex polygon, as x0, y0, x1, y1, ... */
    void fillPolygon(double[] xy, int argb);
    /**
     * Unlike everything else, the width and the stipple are in screen pixels and do not grow with the matrices, as with
     * OpenGL lines. Bit (n / stippleFactor) % 16 of the pattern says whether pixel n along the line is drawn.
     */
    void line(double x1, double y1, double x2, double y2, float width, int argb, int stippleFactor, short stipplePattern);
    /** The selection highlight of text fields (GL color logic OR_REVERSE). A translucent fill is an acceptable stand-in. */
    void highlightRect(double x, double y, double width, double height, int argb);

    // === Images ===
    /**
     * Part of an image. u, v, uWidth and vHeight are in a 256 x 256 space that covers the whole image, whatever its real
     * size. Every pixel is multiplied by the tint, including its alpha. Sample with the nearest pixel.
     */
    void texturedRect(ResourceLocation image, double x, double y, double width, double height,
                      double u, double v, double uWidth, double vHeight, int tintArgb);
    /** The 16 x 16 icon of an item at x, y, without its count. */
    void item(ItemStack stack, int x, int y, int tintArgb);
    /** The still texture of a fluid. */
    void fluid(String fluidName, int x, int y, int width, int height, int tintArgb);
    /** The face of a player's skin. */
    void playerHead(UUID player, int x, int y, int width, int height);

    // === Text ===
    /** One line of text, which may hold Minecraft's section sign formatting codes. y is the top of the line. */
    void text(String text, float x, float y, int argb, boolean shadow);
    int textWidth(String text);
    int lineHeight();

    // === Items ===
    String itemName(ItemStack stack);
    /** The tooltip of an item, the name first. */
    default List<String> itemTooltip(ItemStack stack)
    {
        return new ArrayList<>(Collections.singletonList(itemName(stack)));
    }
    /** What a stack with a wildcard damage value or an ore dictionary name stands for. Shown in turn. */
    default List<ItemStack> itemVariants(BigItemStack stack)
    {
        ItemStack base = stack.getBaseStack().copy();
        base.setItemDamage(0);
        return Collections.singletonList(base);
    }

    // === Game state the task and reward panels show. The defaults suit a host that cannot tell. ===
    default String fluidName(String fluid) { return fluid; }
    default String entityName(String entity) { return entity; }
    default String dimensionName(int dimension) { return String.valueOf(dimension); }
    /** Where the player stands, for location tasks, or null. */
    default PlayerPosition playerPosition() { return null; }
    /** The display of an advancement, or null if it is unknown. */
    default Advancement advancement(String id) { return null; }
    /** What a recipe makes, or null if it is unknown. A stack with no items stands for a recipe without a fixed output. */
    default ItemStack recipeOutput(String recipe) { return null; }

    final class PlayerPosition
    {
        public final double x, y, z;
        public final int dimension;

        public PlayerPosition(double x, double y, double z, int dimension)
        {
            this.x = x;
            this.y = y;
            this.z = z;
            this.dimension = dimension;
        }

        public double distance(double toX, double toY, double toZ)
        {
            return Math.sqrt((x - toX) * (x - toX) + (y - toY) * (y - toY) + (z - toZ) * (z - toZ));
        }
    }

    final class Advancement
    {
        public final String title;
        public final String description;
        public final ItemStack icon;

        public Advancement(String title, String description, ItemStack icon)
        {
            this.title = title;
            this.description = description;
            this.icon = icon;
        }
    }

    // === Clipping ===
    /** Limits drawing to this rectangle (in the current matrix) and to the clips already pushed. */
    void pushClip(double x, double y, double width, double height);
    void popClip();

    /** Remember the chosen theme, and put it back into {@link GuiSettings#curTheme} before QuestGui.install. */
    default void saveTheme(String themeId)
    {
    }

    // === Tooltip ===
    /** Called last in a frame, without matrices or clips. The stack is the hovered item, or null. */
    default void drawTooltip(List<String> lines, ItemStack stack, int mouseX, int mouseY, int screenWidth, int screenHeight)
    {
        Tooltips.draw(this, lines, mouseX, mouseY, screenWidth, screenHeight);
    }

    // === Sound, language, screens, input ===
    /** A sound event name such as "minecraft:ui.button.click". */
    void playSound(String sound);
    /** The text of a language key with the arguments filled in, or null if there is no such key. */
    String translate(String key, Object... args);
    /** Shows the screen, calling {@link GuiScreen#init}; null closes the GUI. */
    void openScreen(GuiScreen screen);
    GuiScreen currentScreen();
    String getClipboard();
    void setClipboard(String text);
    boolean isShiftDown();
    boolean isCtrlDown();
    boolean isAltDown();
}

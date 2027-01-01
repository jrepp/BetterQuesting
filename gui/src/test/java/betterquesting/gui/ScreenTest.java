package betterquesting.gui;

import betterquesting.storage.QuestSettings;
import betterquesting.api2.client.gui.misc.PointerGlow;
import betterquesting.api2.storage.DBEntry;
import betterquesting.api2.client.gui.panels.lists.CanvasQuestDatabase;
import betterquesting.api2.client.gui.misc.GuiTransform;
import betterquesting.api2.client.gui.misc.GuiRectangle;
import betterquesting.api2.client.gui.controls.PanelButton;
import betterquesting.api.questing.IQuest;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.utils.BigItemStack;
import betterquesting.compat.mc.Item;
import betterquesting.compat.mc.ItemStack;
import bq_standard.client.gui.GuiLootChest;
import betterquesting.api2.client.gui.GuiScreenCanvas;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.panels.IGuiCanvas;
import betterquesting.api2.client.gui.panels.IGuiPanel;
import betterquesting.api2.client.gui.panels.lists.CanvasScrolling;
import betterquesting.client.gui2.GuiHome;
import betterquesting.client.gui2.GuiQuest;
import betterquesting.client.gui2.GuiQuestHelp;
import betterquesting.client.gui2.GuiQuestLines;
import betterquesting.client.gui2.GuiThemes;
import betterquesting.client.gui2.party.GuiPartyCreate;
import betterquesting.client.gui2.party.GuiPartyInvite;
import betterquesting.client.gui2.party.GuiPartyManage;
import betterquesting.client.themes.ThemeRegistry;
import betterquesting.compat.gui.GuiScreen;
import betterquesting.compat.gui.GuiSettings;
import betterquesting.compat.gui.Keyboard;
import betterquesting.compat.gui.QuestGui;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ScreenTest
{
    private QuestBook book;
    private Java2DBackend screen;

    @BeforeEach
    void setUp()
    {
        start(480, 270);
    }

    private void start(int width, int height)
    {
        start(width, height, "betterquesting:light");
    }

    private void start(int width, int height, String theme)
    {
        book = QuestBook.create();
        screen = new Java2DBackend(width, height);
        GuiSettings.curTheme = theme;
        QuestGui.install(screen, book);
        book.record();
        // The screen is static in the original: forget the chapter of an earlier test
        betterquesting.compat.gui.Minecraft.getMinecraft().displayGuiScreen(new GuiHome(null));
        screen.frame(0, 0);
    }

    // === Helpers ===

    private List<RecordingBackend.Op> ops(String kind, String what)
    {
        return screen.ops.stream().filter(op -> op.kind.equals(kind) && op.what.contains(what)).collect(Collectors.toList());
    }

    private RecordingBackend.Op only(String kind, String what)
    {
        List<RecordingBackend.Op> found = ops(kind, what);
        assertFalse(found.isEmpty(), () -> "No " + kind + " '" + what + "' among " + screen.ops.stream().filter(o -> o.kind.equals(kind)).map(o -> o.what).collect(Collectors.toList()));
        return found.get(0);
    }

    private boolean shows(String text)
    {
        return !ops("text", text).isEmpty();
    }

    private void click(double x, double y)
    {
        GuiScreen current = screen.currentScreen();
        current.mouseClick((int)x, (int)y, 0);
        current.mouseRelease((int)x, (int)y, 0);
        if(screen.currentScreen() != null) screen.frame((int)x, (int)y);
    }

    private void click(RecordingBackend.Op op)
    {
        click(op.centerX(), op.centerY());
    }

    private void clickText(String text)
    {
        click(only("text", text));
    }

    /** The icon button at the left edge of the quest line screen: 0 chapters, 1 description, 2 claim all, 3 fit, 4 lock. */
    private void sidebar(int index)
    {
        click(GuiSettingsMargin() + 24, GuiSettingsMargin() + 32 + index * 16);
    }

    private static int GuiSettingsMargin()
    {
        return 16;
    }

    /** Trays slide for 200 ms, and zooming and scrolling follow their targets over time. */
    private void settle()
    {
        hold(0, 0);
    }

    /** The original animates by the clock, so this waits real time. */
    private void hold(int mx, int my)
    {
        long end = System.currentTimeMillis() + 400;
        while(System.currentTimeMillis() < end) screen.frame(mx, my);
        screen.frame(mx, my);
    }

    private void openChapter(String name)
    {
        clickText("Quests");
        settle();
        assertInstanceOf(GuiQuestLines.class, screen.currentScreen());
        // The chapter tray is open on a first visit only, later the last chapter is shown
        if(!shows(name)) sidebar(0);
        settle();
        clickText(name);
        settle();
    }

    private void shot(String name, int mx, int my)
    {
        screen.screenshot(new File(System.getProperty("bq.screens", "build/screens"), name + ".png"), mx, my);
    }

    // === Tests ===

    @Test
    void lootWindowShowsWhatWasWon()
    {
        List<BigItemStack> won = new ArrayList<>();
        for(String id : new String[]{"bread", "apple", "torch", "compass", "clock", "bucket", "ladder", "paper", "lantern"})
        {
            won.add(new BigItemStack(new ItemStack(new Item("minecraft:" + id), 1, 0)));
        }
        won.get(0).stackSize = 12;

        screen.sounds.clear();
        betterquesting.compat.gui.Minecraft.getMinecraft().displayGuiScreen(new GuiLootChest(null, won, "Invented finds"));
        screen.frame(0, 0);

        assertTrue(shows("Invented finds"));
        assertEquals(9, ops("item", "").size());
        // Nine stacks make rows of four, as in the original
        assertEquals(only("item", "bread").centerY(), only("item", "compass").centerY());
        assertTrue(only("item", "clock").centerY() < only("item", "bread").centerY());
        assertTrue(screen.images.contains("bq_standard:textures/gui/gui_elements.png"));
        assertTrue(screen.sounds.contains("minecraft:block.chest.open"));
        shot("loot_chest", 0, 0);
    }

    @Test
    void homeOpens()
    {
        for(String label : new String[]{"Exit", "Quests", "Party", "Theme"}) assertTrue(shows(label), label);
        assertTrue(screen.images.contains("betterquesting:textures/gui/default_title.png"));
        shot("home", 0, 0);
        clickText("Exit");
        assertNull(screen.currentScreen());
        assertTrue(screen.sounds.contains("minecraft:ui.button.click"));
    }

    @Test
    void firstVisitShowsChaptersWithoutClickingTheBookmark() throws ReflectiveOperationException
    {
        // A previous test may have retained the last chapter across screen instances.
        var selection = GuiQuestLines.class.getDeclaredField("selectedLineId");
        selection.setAccessible(true);
        selection.setInt(null, -1);
        clickText("Quests");
        settle();
        assertTrue(shows("The Orchard"));
        assertTrue(shows("The Lighthouse"));
    }

    @Test
    void questLinesListChaptersAndDrawQuestsAndDependencies()
    {
        clickText("Quests");
        settle();
        if(!shows("The Orchard")) sidebar(0); // a chapter left over from an earlier visit keeps the tray shut
        settle();
        assertTrue(shows("The Orchard"));
        assertTrue(shows("The Lighthouse"));
        shot("quest_lines_chapters", 0, 0);

        clickText("The Orchard");
        settle();
        for(String icon : new String[]{"sapling", "apple", "barrel", "honeycomb"}) only("item", icon);
        // sapling to apples and hives, apples to cider, cider and hives to the festival, which is foreshadowed
        only("item", "lantern");
        assertEquals(5, ops("line", "").size());
        shot("quest_lines", 0, 0);

        RecordingBackend.Op apple = only("item", "apple");
        screen.frame((int)apple.centerX(), (int)apple.centerY());
        assertTrue(shows("Gather Apples"), "tooltip");
        assertTrue(shows("Unclaimed rewards"), "tooltip state");
        shot("quest_lines_tooltip", (int)apple.centerX(), (int)apple.centerY());

        sidebar(1);
        settle();
        assertTrue(shows("Grow an orchard"), "chapter description");
        shot("quest_lines_description", 0, 0);
    }

    @Test
    void draggingMovesAndScrollingZooms()
    {
        openChapter("The Orchard");
        GuiScreen lines = screen.currentScreen();
        double fitted = only("item", "sapling").area.getWidth();

        for(int i = 0; i < 6; i++) lines.mouseScroll(260, 140, -1);
        settle(); // the zoom is animated
        double zoomedIn = only("item", "apple").area.getWidth();
        assertTrue(zoomedIn > fitted * 1.2, fitted + " -> " + zoomedIn);
        shot("quest_lines_zoomed", 0, 0);

        // Panning has no room along the tighter side of a fitted view, so drag after zooming in
        RecordingBackend.Op before = only("item", "apple");
        lines.mouseClick(200, 245, 0);
        screen.frame(200, 245);
        hold(180, 230); // the scrolling is animated too
        lines.mouseRelease(180, 230, 0);
        screen.frame(180, 230);
        RecordingBackend.Op dragged = only("item", "apple");
        assertEquals(before.centerX() - 20, dragged.centerX(), 2);
        assertEquals(before.centerY() - 15, dragged.centerY(), 2);
        assertSame(lines, screen.currentScreen(), "a drag is not a click");

        for(int i = 0; i < 20; i++) lines.mouseScroll(260, 140, 1);
        settle();
        assertTrue(only("item", "apple").area.getWidth() < fitted);

        sidebar(3);
        settle();
        assertEquals(fitted, only("item", "sapling").area.getWidth(), 1, "fit to window");
    }

    /** No player screen of the original searches quests; the framework's search list does, so it is tried alone. */
    @Test
    void searchWorks()
    {
        List<CanvasQuestDatabase> lists = new ArrayList<>();
        GuiScreenCanvas search = new GuiScreenCanvas(null)
        {
            @Override
            public void initPanel()
            {
                super.initPanel();
                CanvasQuestDatabase list = new CanvasQuestDatabase(new GuiTransform())
                {
                    @Override
                    protected boolean addResult(DBEntry<IQuest> entry, int index, int width)
                    {
                        String name = entry.getValue().getProperty(NativeProps.NAME);
                        addPanel(new PanelButton(new GuiRectangle(0, index * 16, width, 16, 0), -1, name));
                        return true;
                    }
                };
                addPanel(list);
                lists.add(list);
            }
        };
        screen.openScreen(search);
        screen.frame(0, 0);
        screen.frame(0, 0);
        assertEquals(6, lists.get(0).getResults().size());
        lists.get(0).setSearchFilter("APPLE");
        screen.frame(0, 0);
        screen.frame(0, 0);
        assertEquals(List.of(1), lists.get(0).getResults().stream().map(DBEntry::getID).collect(Collectors.toList()));
        assertTrue(shows("Gather Apples"));
        assertFalse(shows("Press Cider"));
    }

    @Test
    void partyInvitesByTypedOrListedName()
    {
        QuestBook.party();
        clickText("Party");
        assertInstanceOf(GuiPartyManage.class, screen.currentScreen());
        clickText("Invite");
        assertInstanceOf(GuiPartyInvite.class, screen.currentScreen());
        assertTrue(shows("Username"));
        assertTrue(shows("Finch"));
        click(100, 56);
        for(char c : "Lark".toCharArray()) screen.currentScreen().keyTyped(c, 0);
        screen.currentScreen().keyTyped('\b', Keyboard.KEY_BACK);
        screen.currentScreen().keyTyped('e', Keyboard.KEY_E);
        screen.frame(0, 0);
        assertInstanceOf(GuiPartyInvite.class, screen.currentScreen(), "E is text here, not the key that closes");
        assertTrue(shows("Lare"));
        shot("party_invite", 0, 0);
        clickText("Finch");
        assertEquals(List.of("party 3"), book.requests);
    }

    @Test
    void questShowsDescriptionTasksAndRewardsAndClaimsOnce()
    {
        openChapter("The Orchard");
        click(only("item", "apple"));
        assertInstanceOf(GuiQuest.class, screen.currentScreen());
        assertTrue(shows("Gather Apples"));
        assertTrue(shows("The first fruit"));
        assertTrue(shows("Retrieval"), "task title");
        assertTrue(shows("16 Apple") || shows("Apple"), "task item");
        assertTrue(shows("Ladder"), "reward choice");
        shot("quest", 0, 0);

        clickText("Claim");
        assertEquals(List.of("claim [1]"), book.requests);

        clickText("Pruning Shears");
        assertEquals(1, book.requests.size(), "the name is not the button");
        click(only("item", "pruning_shears"));
        assertEquals("choice 1 0 0", book.requests.get(1));

        clickText(">");
        assertTrue(shows("+5L"), "second reward");
        shot("quest_xp_reward", 0, 0);

        clickText("Back");
        assertInstanceOf(GuiQuestLines.class, screen.currentScreen());
        screen.currentScreen().back();
        assertInstanceOf(GuiHome.class, screen.currentScreen());
    }

    @Test
    void checkboxAndDetect()
    {
        openChapter("The Orchard");
        click(only("item", "barrel"));
        assertTrue(shows("Checkbox"));
        // The cross is the checkbox
        int x = 16 + (480 - 32) * 3 / 4;
        click(x, 135);
        clickText("Detect/Submit");
        assertEquals(List.of("click 2 0", "detect [2]"), book.requests);
        shot("quest_checkbox", 0, 0);
    }

    @Test
    void claimAll()
    {
        openChapter("The Orchard");
        sidebar(2);
        assertEquals(List.of("claim [1]"), book.requests);
    }

    @Test
    void themes()
    {
        clickText("Theme");
        assertInstanceOf(GuiThemes.class, screen.currentScreen());
        assertTrue(shows("Standard Light"));
        shot("themes", 0, 0);

        clickText("Standard Dark");
        assertEquals("bq_standard:dark", GuiSettings.curTheme);
        assertTrue(screen.images.contains("bq_standard:textures/gui/gui_themes.png"));
        shot("themes_dark", 0, 0);

        clickText("Done");
        assertInstanceOf(GuiHome.class, screen.currentScreen());
    }

    @Test
    void everyThemeDraws()
    {
        openChapter("The Orchard");
        for(betterquesting.api2.client.gui.themes.IGuiTheme theme : ThemeRegistry.INSTANCE.getAllThemes())
        {
            ThemeRegistry.INSTANCE.setTheme(theme.getID());
            screen.openScreen(screen.currentScreen());
            settle();
            shot("theme_" + theme.getID().getPath(), 0, 0);
            checkAssets();
        }
    }

    @Test
    void midnightShowsProgress()
    {
        start(480, 270, "betterquesting:midnight");
        assertTrue(shows("2 of 6 quests complete"));
        assertFalse(screen.images.contains("betterquesting:textures/gui/default_title.png"));
        shot("midnight_home", 190, 236);

        clickText("Quests");
        settle();
        if(!shows("The Lighthouse")) sidebar(0);
        settle();
        shot("midnight_chapters", 100, 48);
        clickText("The Lighthouse");
        settle();
        sidebar(0);
        settle();
        clickText("The Orchard");
        settle();
        assertTrue(shows("2 / 5"));
        RecordingBackend.Op apple = only("item", "apple");
        shot("midnight_tooltip", (int)apple.centerX(), (int)apple.centerY());
        click(apple);
        hold(100, 232);
        shot("midnight_quest", 100, 232);

        screen.openScreen(new GuiThemes(null));
        shot("midnight_themes", 0, 0);
        QuestBook.party();
        screen.openScreen(new GuiPartyManage(null));
        shot("midnight_party", 0, 0);
    }

    @Test
    void booksKeepTheirOwnHomePicture()
    {
        String own = "betterquesting:textures/gui/new_gui.png";
        QuestSettings.INSTANCE.setProperty(NativeProps.HOME_IMAGE, own);
        try
        {
            start(480, 270, "betterquesting:midnight");
            QuestSettings.INSTANCE.setProperty(NativeProps.HOME_IMAGE, own);
            screen.openScreen(new GuiHome(null));
            screen.frame(0, 0);
            assertTrue(screen.images.contains(own));
        } finally
        {
            QuestSettings.INSTANCE.setProperty(NativeProps.HOME_IMAGE, NativeProps.HOME_IMAGE.getDefault());
        }
    }

    @Test
    void glowFollowsThePointerAndFades()
    {
        PointerGlow glow = new PointerGlow();
        glow.update(false, 0, 1000);
        assertEquals(0F, glow.getLevel());
        glow.update(true, 7, 1000);
        glow.update(true, 9, 1060);
        assertEquals(0.5F, glow.getLevel(), 0.01F);
        assertTrue(glow.getGlint() > 0F);
        glow.update(true, 9, 2000);
        assertEquals(1F, glow.getLevel());
        assertTrue(glow.getGlint() < 0F, "the glint passes once");
        glow.update(false, 300, 2000);
        glow.update(false, 300, 2110);
        assertEquals(0.5F, glow.getLevel(), 0.01F);
        assertEquals(9, glow.getX(), "the light fades where it was");
        glow.update(false, 300, 3000);
        assertEquals(0F, glow.getLevel());
    }

    @Test
    void partyAndHelp()
    {
        clickText("Party");
        assertInstanceOf(GuiPartyCreate.class, screen.currentScreen());
        shot("party_create", 0, 0);
        clickText("Create");
        QuestBook.party();
        QuestGui.refresh();
        assertInstanceOf(GuiPartyManage.class, screen.currentScreen());
        screen.frame(0, 0);
        assertTrue(shows("Wren"));
        shot("party", 0, 0);
        clickText("Leave");
        assertEquals(List.of("party 0", "party 5"), book.requests);

        screen.openScreen(new GuiQuestHelp(null));
        screen.frame(0, 0);
        assertTrue(shows("Back"));
    }

    @Test
    void escapeCloses()
    {
        screen.currentScreen().keyTyped((char)27, Keyboard.KEY_ESCAPE);
        assertNull(screen.currentScreen());
    }

    @ParameterizedTest
    @CsvSource({"480,270,light", "960,540,light", "480,270,midnight", "960,540,midnight"})
    void layoutFitsAndAssetsExist(int width, int height, String theme)
    {
        start(width, height, "betterquesting:" + theme);
        check("home");
        List<Runnable> screens = new ArrayList<>();
        screens.add(() -> clickText("Theme"));
        screens.add(() -> clickText("Party"));
        screens.add(() -> {
            QuestBook.party();
            clickText("Party");
        });
        screens.add(() -> {
            openChapter("The Orchard");
            check("lines");
            click(only("item", "apple"));
        });
        screens.add(() -> {
            openChapter("The Orchard");
            click(only("item", "sapling"));
        });
        for(int i = 0; i < screens.size(); i++)
        {
            screen.openScreen(new GuiHome(null));
            betterquesting.compat.gui.Minecraft.getMinecraft().displayGuiScreen(new GuiHome(null));
            screen.frame(0, 0);
            screens.get(i).run();
            settle();
            check("screen" + i);
            shot(theme + "_" + width + "x" + height + "_" + i, 0, 0);
        }
    }

    private void check(String name)
    {
        screen.frame(0, 0);
        for(RecordingBackend.Op op : screen.ops)
        {
            assertTrue(op.area.getMinX() >= 0 && op.area.getMinY() >= 0 && op.area.getMaxX() <= screen.width
                    && op.area.getMaxY() <= screen.height, () -> name + " draws off screen: " + op);
        }
        GuiScreenCanvas canvas = (GuiScreenCanvas)screen.currentScreen();
        List<String> outside = new ArrayList<>();
        for(IGuiPanel panel : canvas.getChildren()) inside(panel, canvas.getTransform(), "", outside);
        assertEquals(List.of(), outside, name);
        checkAssets();
    }

    /** No panel reaches out of its parent, unless the parent scrolls and so clips it. */
    private void inside(IGuiPanel panel, IGuiRect parent, String path, List<String> outside)
    {
        if(!panel.isEnabled()) return;
        IGuiRect rect = panel.getTransform();
        String here = path + "/" + panel.getClass().getSimpleName();
        if(rect.getX() < parent.getX() || rect.getY() < parent.getY()
                || rect.getX() + rect.getWidth() > parent.getX() + parent.getWidth()
                || rect.getY() + rect.getHeight() > parent.getY() + parent.getHeight())
        {
            outside.add(here + " " + rect.getX() + "," + rect.getY() + " " + rect.getWidth() + "x" + rect.getHeight()
                    + " in " + parent.getX() + "," + parent.getY() + " " + parent.getWidth() + "x" + parent.getHeight());
        }
        if(panel instanceof IGuiCanvas && !(panel instanceof CanvasScrolling))
        {
            for(IGuiPanel child : ((IGuiCanvas)panel).getChildren()) inside(child, rect, here, outside);
        }
    }

    private void checkAssets()
    {
        for(String image : screen.images) assertNotNull(screen.texture(image), "missing texture " + image);
        assertEquals(java.util.Set.of(), screen.missingKeys, "missing language keys");
    }
}

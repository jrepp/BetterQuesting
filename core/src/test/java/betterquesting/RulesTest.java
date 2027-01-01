package betterquesting;

import betterquesting.api.enums.EnumPartyStatus;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.party.IParty;
import betterquesting.api.storage.BQ_Settings;
import betterquesting.api.utils.UnreadableFileException;
import betterquesting.commands.AdminCommands;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.MinecraftServer;
import betterquesting.compat.mc.Item;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.handlers.SaveLoadHandler;
import betterquesting.network.PacketAssembly;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.network.handlers.NetQuestAction;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.party.PartyManager;
import betterquesting.storage.QuestSettings;
import bq_standard.XPHelper;
import bq_standard.handlers.EventHandler;
import bq_standard.network.handlers.NetTaskCheckbox;
import bq_standard.rewards.RewardChoice;
import bq_standard.rewards.loot.LootGroup;
import bq_standard.rewards.loot.LootRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static betterquesting.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class RulesTest
{
    private final Fakes.Player alice = new Fakes.Player(ALICE, "alice");
    private final Fakes.Player bob = new Fakes.Player(BOB, "bob");
    private final Fakes.Server server = new Fakes.Server();

    @BeforeEach
    void setUp()
    {
        Fixtures.setUp();
        captureLogs();
        server.players.add(alice);
        server.players.add(bob);
        MinecraftServer.setInstance(server);
        QuestSettings.INSTANCE.setProperty(NativeProps.EDIT_MODE, false);
    }

    @AfterEach
    void tearDown()
    {
        MinecraftServer.setInstance(null);
        ItemResolver.setInstance(new ItemResolver());
    }

    private static String item(String id, int count)
    {
        return "{'id:8': '" + id + "', 'Count:3': " + count + ", 'Damage:2': 0, 'OreDict:8': ''}";
    }

    private static String quest(String tasks, String rewards)
    {
        return "{'properties:10': {'betterquesting:10': {'name:8': 'Invented'}}, 'tasks:9': {" + tasks + "}, 'rewards:9': {" + rewards + "}}";
    }

    private static IQuest add(int id, String json)
    {
        IQuest quest = QuestDatabase.INSTANCE.createNew(id);
        quest.readFromNBT(nbt(json));
        return quest;
    }

    private static String retrieval(boolean consume, String id, int count)
    {
        return "'0:10': {'taskID:8': 'bq_standard:retrieval', 'index:3': 0, 'consume:1': " + (consume ? 1 : 0) + ", 'requiredItems:9': {'0:10': " + item(id, count) + "}}";
    }

    private static final String CHECKBOX = "'0:10': {'taskID:8': 'bq_standard:checkbox', 'index:3': 0}";
    private static final String APPLES = "'0:10': {'rewardID:8': 'bq_standard:item', 'index:3': 0, 'rewards:9': {'0:10': " + item("minecraft:apple", 3) + "}}";
    private static final String COMMAND = "'1:10': {'rewardID:8': 'bq_standard:command', 'index:3': 1, 'command:8': '/say VAR_NAME'}";

    private IQuest completed(String rewards)
    {
        IQuest quest = add(0, quest(CHECKBOX, rewards));
        NetTaskCheckbox.check(alice, 0, 0);
        quest.update(alice);
        assertTrue(quest.isComplete(ALICE));
        return quest;
    }

    @ParameterizedTest
    @CsvSource({"false,5,0", "true,0,0", "false,1,1"})
    void retrieval(boolean consume, int left, int incomplete)
    {
        IQuest quest = add(0, quest(retrieval(consume, "minecraft:stone", 5), ""));
        alice.inventory.slots[0] = new ItemStack(new Item("minecraft:stone"), incomplete == 1 ? 4 : 5, 0);
        if(incomplete == 1) left = 4;

        quest.detect(alice);
        quest.update(alice);

        assertEquals(incomplete == 0, quest.isComplete(ALICE));
        assertEquals(consume ? 0 : left, alice.inventory.count("minecraft:stone"));
    }

    @Test
    void rewardIsPaidOnce()
    {
        IQuest quest = completed(APPLES + "," + COMMAND);

        NetQuestAction.claimQuest(new int[]{0}, alice);
        NetQuestAction.claimQuest(new int[]{0}, alice);
        quest.claimReward(alice);

        assertEquals(3, alice.inventory.count("minecraft:apple"));
        assertEquals(List.of("say alice"), alice.commands);
        assertTrue(quest.hasClaimed(ALICE));
    }

    @Test
    void rewardThatClaimsAgainOrThrowsIsPaidOnce()
    {
        IQuest quest = completed(APPLES + "," + COMMAND);
        alice.onCommand = () -> {
            quest.claimReward(alice);
            throw new IllegalStateException("invented");
        };

        quest.claimReward(alice);
        quest.claimReward(alice);

        assertEquals(3, alice.inventory.count("minecraft:apple"));
        assertEquals(1, alice.commands.size());
        assertTrue(quest.hasClaimed(ALICE));
    }

    @Test
    void claimFromTwoThreadsPaysOnce() throws InterruptedException
    {
        IQuest quest = completed(COMMAND);
        AtomicInteger paid = new AtomicInteger();
        alice.onCommand = paid::incrementAndGet;
        CountDownLatch start = new CountDownLatch(1);
        List<Thread> threads = new ArrayList<>();
        for(int i = 0; i < 8; i++)
        {
            Thread t = new Thread(() -> {
                try { start.await(); } catch(InterruptedException e) { return; }
                quest.claimReward(alice);
            });
            t.start();
            threads.add(t);
        }
        start.countDown();
        for(Thread t : threads) t.join();

        assertEquals(1, paid.get());
    }

    @ParameterizedTest
    @CsvSource({"item", "choice", "command"})
    void unknownItemOrCommandRefusesTheClaim(String kind)
    {
        ItemResolver.setInstance(new ItemResolver()
        {
            @Override
            protected List<ItemStack> translate(ItemStack saved)
            {
                return saved.getItem().getRegistryName().startsWith("gone:") ? Collections.emptyList() : super.translate(saved);
            }
        });
        String reward = switch(kind)
        {
            case "item" -> "'1:10': {'rewardID:8': 'bq_standard:item', 'index:3': 1, 'rewards:9': {'0:10': " + item("gone:thing", 1) + "}}";
            case "choice" -> "'1:10': {'rewardID:8': 'bq_standard:choice', 'index:3': 1, 'choices:9': {'0:10': " + item("gone:thing", 1) + "}}";
            default -> "'1:10': {'rewardID:8': 'bq_standard:command', 'index:3': 1, 'command:8': '/broken'}";
        };
        IQuest quest = completed(APPLES + "," + reward);
        if(kind.equals("choice")) ((RewardChoice)quest.getRewards().getValue(1)).setSelection(ALICE, 0);

        NetQuestAction.claimQuest(new int[]{0}, alice);

        assertFalse(quest.hasClaimed(ALICE));
        assertEquals(0, alice.inventory.count("minecraft:apple"), "nothing of the quest is paid");
        assertEquals(1, alice.messages.size());
    }

    @Test
    void unknownItemIsNeverSubmitted()
    {
        ItemResolver.setInstance(new ItemResolver()
        {
            @Override
            protected List<ItemStack> translate(ItemStack saved) { return Collections.emptyList(); }
        });
        IQuest quest = add(0, quest(retrieval(true, "gone:thing", 1), ""));
        alice.inventory.slots[0] = new ItemStack(new Item("gone:thing"), 1, 0);

        quest.detect(alice);

        assertFalse(quest.isComplete(ALICE));
        assertEquals(1, alice.inventory.count("gone:thing"));
    }

    @Test
    void nothingIsTakenForATaskThatCanNotBeDone()
    {
        ItemResolver.setInstance(new ItemResolver()
        {
            @Override
            protected List<ItemStack> translate(ItemStack saved)
            {
                return saved.getItem().getRegistryName().startsWith("gone:") ? Collections.emptyList() : super.translate(saved);
            }
        });
        IQuest quest = add(0, quest("'0:10': {'taskID:8': 'bq_standard:retrieval', 'index:3': 0, 'consume:1': 1, 'requiredItems:9': {'0:10': "
                + item("minecraft:stone", 1) + ", '1:10': " + item("gone:thing", 1) + "}}", ""));
        alice.inventory.slots[0] = new ItemStack(new Item("minecraft:stone"), 1, 0);

        quest.detect(alice);

        assertEquals(1, alice.inventory.count("minecraft:stone"));
    }

    @Test
    void lockedCheckboxIsIgnored()
    {
        add(0, quest(CHECKBOX, ""));
        IQuest second = add(1, quest(CHECKBOX, ""));
        second.setRequirements(new int[]{0});

        NetTaskCheckbox.check(alice, 1, 0);

        assertFalse(second.getTasks().getValue(0).isComplete(ALICE));
    }

    @Test
    void partySharesProgress()
    {
        IQuest quest = add(0, quest(retrieval(false, "minecraft:stone", 5), ""));
        IParty party = PartyManager.INSTANCE.createNew(0);
        party.setStatus(ALICE, EnumPartyStatus.OWNER);
        party.setStatus(BOB, EnumPartyStatus.MEMBER);
        alice.inventory.slots[0] = new ItemStack(new Item("minecraft:stone"), 2, 0);
        bob.inventory.slots[0] = new ItemStack(new Item("minecraft:stone"), 3, 0);

        quest.detect(alice);
        quest.update(alice);
        quest.update(bob);

        assertTrue(quest.isComplete(ALICE) && quest.isComplete(BOB));
    }

    @Test
    void repeatableQuestResetsAndPaysAgain()
    {
        IQuest quest = add(0, quest(CHECKBOX, APPLES));
        quest.setProperty(NativeProps.REPEAT_TIME, 0);
        NetTaskCheckbox.check(alice, 0, 0);
        quest.update(alice);
        quest.claimReward(alice);
        alice.questCache.updateCache(alice);
        alice.ticksExisted = 20;

        betterquesting.handlers.EventHandler.INSTANCE.onPlayerTick(alice);

        // A reset keeps the quest known as completed, but nothing can be claimed until the task is done again
        assertFalse(quest.hasClaimed(ALICE));
        assertFalse(quest.canClaim(alice));
        NetTaskCheckbox.check(alice, 0, 0);
        quest.update(alice);
        quest.claimReward(alice);
        assertEquals(6, alice.inventory.count("minecraft:apple"));
    }

    @Test
    void xpTaskTakesLevels()
    {
        IQuest quest = add(0, quest("'0:10': {'taskID:8': 'bq_standard:xp', 'index:3': 0, 'amount:3': 2, 'isLevels:1': 1, 'consume:1': 1}", ""));
        alice.level = 3;

        quest.detect(alice);
        quest.update(alice);

        assertTrue(quest.isComplete(ALICE));
        assertEquals(XPHelper.getLevelXP(3) - XPHelper.getLevelXP(2), XPHelper.getPlayerXP(alice));
    }

    @Test
    void craftingEventCounts()
    {
        IQuest quest = add(0, quest("'0:10': {'taskID:8': 'bq_standard:crafting', 'index:3': 0, 'requiredItems:9': {'0:10': " + item("minecraft:stick", 4) + "}}", ""));
        alice.questCache.updateCache(alice);

        EventHandler.INSTANCE.onItemCrafted(alice, new ItemStack(new Item("minecraft:stick"), 4, 0));
        quest.update(alice);

        assertTrue(quest.isComplete(ALICE));
    }

    @Test
    void lootGroupsKeepTheirFormatAndWeights()
    {
        NBTTagCompound saved = nbt("{'groups:9': {'0:10': {'ID:3': 0, 'name:8': 'g', 'weight:3': 1, 'rewards:9': {"
                + "'0:10': {'ID:3': 0, 'weight:3': 1, 'items:9': {'0:10': " + item("minecraft:apple", 1) + "}},"
                + "'1:10': {'ID:3': 1, 'weight:3': 3, 'items:9': {'0:10': " + item("minecraft:stick", 1) + "}}}}}}");
        LootRegistry.INSTANCE.readFromNBT(saved, false);
        LootGroup group = LootRegistry.INSTANCE.getValue(0);
        Random random = new Random(1);
        int sticks = 0;
        for(int i = 0; i < 4000; i++)
        {
            if(group.getRandomReward(random).get(0).getBaseStack().getItem().getRegistryName().equals("minecraft:stick")) sticks++;
        }

        assertEquals(3000, sticks, 150);
        assertEquals(toJson(saved), toJson(LootRegistry.INSTANCE.writeToNBT(new NBTTagCompound(), null)));
        LootRegistry.INSTANCE.reset();
    }

    @ParameterizedTest
    @CsvSource({
            "QuestDatabase.json, not json", "QuestDatabase.json, ''", "QuestDatabase.json, {}",
            "QuestProgress.json, [1]", "QuestingParties.json, {}", "NameCache.json, ''", "LifeDatabase.json, ''"})
    void unreadableFileStopsLoadingAndIsLeftAlone(String name, String content, @TempDir Path dir) throws IOException
    {
        BQ_Settings.defaultDir = dir.resolve("config").toString();
        Path file = dir.resolve("betterquesting").resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);

        assertThrows(UnreadableFileException.class, () -> SaveLoadHandler.INSTANCE.loadDatabases(dir.toFile()));
        SaveLoadHandler.INSTANCE.saveDatabases();

        assertEquals(content, Files.readString(file));
        assertFalse(SaveLoadHandler.INSTANCE.isLoaded());
        try(var files = Files.list(file.getParent()))
        {
            assertEquals(1, files.count(), "nothing else is written");
        }
    }

    @Test
    void claimSurvivesSaveAndReload(@TempDir Path dir)
    {
        BQ_Settings.defaultDir = dir.resolve("config").toString();
        SaveLoadHandler.INSTANCE.loadDatabases(dir.toFile());
        completed(APPLES).claimReward(alice);
        SaveLoadHandler.INSTANCE.markDirty();
        SaveLoadHandler.INSTANCE.saveDatabases();

        SaveLoadHandler.INSTANCE.loadDatabases(dir.toFile());
        NetQuestAction.claimQuest(new int[]{0}, alice);

        assertTrue(QuestDatabase.INSTANCE.getValue(0).hasClaimed(ALICE));
        assertEquals(3, alice.inventory.count("minecraft:apple"));
    }

    @ParameterizedTest
    @CsvSource({"../escape", "a/b", "..", "x.json"})
    void commandFileNamesStayInTheirFolder(String name, @TempDir Path dir)
    {
        BQ_Settings.defaultDir = dir.resolve("config").toString();

        assertFalse(AdminCommands.defaultSave((key, args) -> {}, name));
        assertFalse(Files.exists(dir.resolve("config")));
    }

    private static NBTTagCompound message(int bytes)
    {
        NBTTagCompound tag = new NBTTagCompound();
        byte[] data = new byte[bytes];
        new Random(2).nextBytes(data);
        tag.setByteArray("data", data);
        tag.setString("ID", "betterquesting:quest_action");
        return tag;
    }

    @Test
    void largeMessagesAreSplitAndJoined() throws IOException
    {
        PacketAssembly assembly = new PacketAssembly(200_000, 400_000);
        NBTTagCompound sent = message(100_000);
        NBTTagCompound got = null;
        List<NBTTagCompound> parts = PacketAssembly.splitPacket(sent);
        assertTrue(parts.size() > 4);

        for(NBTTagCompound part : parts) got = assembly.assemblePacket(ALICE, PacketAssembly.decode(PacketAssembly.encode(part)));

        assertEquals(sent, got);
        assertEquals(0, assembly.openCount());
    }

    @ParameterizedTest
    @CsvSource({"huge,0", "negative,0", "gap,0", "early,0", "overrun,0", "empty,0"})
    void badFragmentsAreRefused(String kind, int open)
    {
        PacketAssembly assembly = new PacketAssembly(1000, 1000);
        NBTTagCompound part = new NBTTagCompound();
        part.setInteger("size", kind.equals("huge") ? Integer.MAX_VALUE : kind.equals("negative") ? -1 : 100);
        part.setInteger("index", kind.equals("gap") ? 50 : 0);
        part.setBoolean("end", kind.equals("early"));
        part.setByteArray("data", new byte[kind.equals("overrun") ? 101 : kind.equals("empty") ? 0 : 10]);

        assertThrows(IOException.class, () -> assembly.assemblePacket(ALICE, part));
        assertEquals(open, assembly.openCount());
    }

    @Test
    void aSenderHasOneOpenMessage() throws IOException
    {
        PacketAssembly assembly = new PacketAssembly(1000, 1000);
        NBTTagCompound part = new NBTTagCompound();
        part.setInteger("size", 100);
        part.setByteArray("data", new byte[10]);

        for(int i = 0; i < 100; i++) assembly.assemblePacket(ALICE, part);

        assertEquals(1, assembly.openCount());
    }

    @Test
    void packetsThatAreNotPacketsAreDropped() throws IOException
    {
        PacketTypeRegistry.INSTANCE.init();
        Random random = new Random(3);
        for(int i = 0; i < 500; i++)
        {
            byte[] junk = new byte[random.nextInt(64)];
            random.nextBytes(junk);
            if(i % 2 == 0 && junk.length > 0) junk[0] = 10;
            PacketTypeRegistry.INSTANCE.receive(alice, junk);
        }
        PacketTypeRegistry.INSTANCE.receive(alice, new byte[100_000]);

        NBTTagCompound unknown = new NBTTagCompound();
        unknown.setString("ID", "betterquesting:nothing");
        for(NBTTagCompound part : PacketAssembly.splitPacket(unknown)) PacketTypeRegistry.INSTANCE.receive(alice, PacketAssembly.encode(part));
    }

    @ParameterizedTest
    @CsvSource({"quest_edit", "chapter_edit", "station_edit", "import", "setting_sync"})
    void editingIsRefused(String id) throws IOException
    {
        PacketTypeRegistry.INSTANCE.init();
        add(0, quest(CHECKBOX, ""));
        alice.op = true;
        NBTTagCompound payload = nbt("{'action:3': 1, 'questIDs:11': [0], 'data:10': {'betterquesting:10': {'editmode:1': 1}}}");
        payload.setString("ID", "betterquesting:" + id);

        for(NBTTagCompound part : PacketAssembly.splitPacket(payload)) PacketTypeRegistry.INSTANCE.receive(alice, PacketAssembly.encode(part));

        assertNotNull(QuestDatabase.INSTANCE.getValue(0));
        assertFalse(QuestSettings.INSTANCE.getProperty(NativeProps.EDIT_MODE));
    }
}

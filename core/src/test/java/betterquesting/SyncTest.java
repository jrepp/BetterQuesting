package betterquesting;

import betterquesting.api.enums.EnumPartyStatus;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.party.IParty;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.MinecraftServer;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.network.ClientEvents;
import betterquesting.network.ItemTable;
import betterquesting.network.PacketAssembly;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.network.handlers.*;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.QuestLineDatabase;
import betterquesting.questing.party.PartyManager;
import betterquesting.storage.LifeDatabase;
import betterquesting.storage.NameCache;
import betterquesting.storage.QuestSettings;
import bq_standard.network.handlers.NetRewardChoice;
import bq_standard.network.handlers.NetTaskCheckbox;
import bq_standard.rewards.RewardChoice;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.util.*;

import static betterquesting.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SyncTest
{
    private final PacketTypeRegistry registry = PacketTypeRegistry.INSTANCE;
    private final Fakes.Player alice = new Fakes.Player(ALICE, "alice");
    private final Fakes.Player bob = new Fakes.Player(BOB, "bob");
    private final List<byte[]> toAlice = new ArrayList<>();
    private final List<byte[]> fromAlice = new ArrayList<>();
    private final List<NBTTagCompound> notices = new ArrayList<>();
    private int changes = 0;

    @BeforeEach
    void setUp()
    {
        Fixtures.setUp();
        captureLogs();
        registry.init();
        registry.initClient();
        registry.resetClient();
        registry.setClientPlayer(ALICE);
        registry.setClientEvents(new ClientEvents()
        {
            @Override
            public void databaseChanged() { changes++; }

            @Override
            public void notification(NBTTagCompound notice) { notices.add(notice); }
        });
        Fakes.Server server = new Fakes.Server();
        server.players.add(alice);
        server.players.add(bob);
        MinecraftServer.setInstance(server);
        PacketSender.INSTANCE.setTransport((player, frame) -> { if(player == alice) toAlice.add(frame); });
        PacketSender.INSTANCE.setClientTransport(fromAlice::add);
    }

    @AfterEach
    void tearDown()
    {
        MinecraftServer.setInstance(null);
        PacketSender.INSTANCE.setTransport(null);
        PacketSender.INSTANCE.setClientTransport(null);
        registry.setClientEvents(null);
        registry.setClientPlayer(null);
        ItemResolver.setInstance(new ItemResolver());
        registry.resetClient();
    }

    private static String stack(String id, int count)
    {
        return "{'id:8': '" + id + "', 'Count:3': " + count + ", 'Damage:2': 0, 'OreDict:8': ''}";
    }

    private void book()
    {
        QuestSettings.INSTANCE.setProperty(NativeProps.EDIT_MODE, false);
        QuestSettings.INSTANCE.setProperty(NativeProps.PACK_NAME, "Invented");
        for(int i = 0; i < 300; i++) // Enough to need several pieces
        {
            IQuest quest = QuestDatabase.INSTANCE.createNew(i);
            quest.readFromNBT(nbt("{'properties:10': {'betterquesting:10': {'name:8': '" + UUID.randomUUID() + UUID.randomUUID() + "'}}, "
                    + "'tasks:9': {'0:10': {'taskID:8': 'bq_standard:retrieval', 'index:3': 0, 'requiredItems:9': {'0:10': " + stack("old:gem", 2 + i) + "}}}, "
                    + "'rewards:9': {'0:10': {'rewardID:8': 'bq_standard:choice', 'index:3': 0, 'choices:9': {'0:10': " + stack("old:lost", 1) + "}}}}"));
        }
        QuestDatabase.INSTANCE.getValue(1).setRequirements(new int[]{0});
        QuestDatabase.INSTANCE.getValue(0).setComplete(ALICE, 5);
        QuestDatabase.INSTANCE.getValue(0).setComplete(BOB, 6);
        QuestLineDatabase.INSTANCE.createNew(0).createNew(1);
        QuestLineDatabase.INSTANCE.createNew(1).createNew(0);
        QuestLineDatabase.INSTANCE.setOrderIndex(1, 0);
        QuestLineDatabase.INSTANCE.setOrderIndex(0, 1);
        IParty party = PartyManager.INSTANCE.createNew(0);
        party.setStatus(ALICE, EnumPartyStatus.OWNER);
        party.setStatus(BOB, EnumPartyStatus.MEMBER);
        NameCache.INSTANCE.updateName(alice);
        NameCache.INSTANCE.updateName(bob);
        LifeDatabase.INSTANCE.setLives(ALICE, 2);
        LifeDatabase.INSTANCE.setLives(BOB, 7);
        alice.questCache.updateCache(alice);

        ItemResolver.setInstance(new ItemResolver()
        {
            @Override
            protected List<ItemStack> translate(ItemStack saved)
            {
                if(saved.getItem().getRegistryName().equals("old:lost")) return Collections.emptyList();
                return super.translate(saved);
            }
        });
    }

    private static Map<String, Object> state()
    {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("settings", QuestSettings.INSTANCE.writeToNBT(new NBTTagCompound()));
        QuestDatabase.INSTANCE.getEntries().forEach((q) -> state.put("quest " + q.getID(), q.getValue().writeToNBT(new NBTTagCompound())));
        state.put("chapters", QuestLineDatabase.INSTANCE.getSortedEntries().stream().map((c) -> c.getID() + " " + c.getValue().writeToNBT(new NBTTagCompound(), null)).toList());
        state.put("parties", PartyManager.INSTANCE.getEntries().stream().map((p) -> p.getValue().writeToNBT(new NBTTagCompound())).toList());
        state.put("alice", NameCache.INSTANCE.getName(ALICE) + " " + NameCache.INSTANCE.getName(BOB));
        state.put("lives", LifeDatabase.INSTANCE.getLives(ALICE));
        QuestDatabase.INSTANCE.getEntries().forEach((q) -> {
            NBTTagCompound progress = q.getValue().writeProgressToNBT(new NBTTagCompound(), List.of(ALICE));
            state.put("progress " + q.getID(), progress);
        });
        return state;
    }

    private void deliver()
    {
        toAlice.forEach(registry::receiveFromServer);
        toAlice.clear();
    }

    @Test
    void clientGetsWhatTheServerHas()
    {
        book();
        Map<String, Object> server = state();
        int[] active = alice.questCache.getActiveQuests();
        NetBulkSync.sendSync(alice);
        NetNotices.sendNotice(new betterquesting.compat.EntityPlayer[]{alice}, null, "main", "sub", "sound");
        assertTrue(toAlice.size() > 10);

        registry.resetClient();
        assertEquals(0, QuestDatabase.INSTANCE.size());
        deliver();

        assertEquals(server, state());
        assertArrayEquals(active, registry.getClientQuestCache().getActiveQuests());
        assertFalse(QuestDatabase.INSTANCE.getValue(0).isComplete(BOB), "another player's progress is not sent");
        assertEquals(7 == LifeDatabase.INSTANCE.getLives(BOB), false, "nor their lives");
        assertEquals("sub", notices.get(0).getString("subText"));
        assertTrue(changes > 0);

        NBTTagCompound gem = ItemTable.live(savedStack("old:gem", 1)).get(0);
        assertEquals("old:gem", gem.getString("id"));
        assertEquals(List.of(), ItemTable.live(savedStack("old:lost", 64)), "no match");
        assertTrue(ItemTable.size() >= 2);

        registry.resetClient();
        assertEquals(0, QuestDatabase.INSTANCE.size() + QuestLineDatabase.INSTANCE.size() + PartyManager.INSTANCE.size() + NameCache.INSTANCE.size() + ItemTable.size());
        assertEquals(0, registry.getClientQuestCache().getActiveQuests().length);
    }

    private static ItemStack savedStack(String id, int count)
    {
        return new ItemStack(nbt(stack(id, count)));
    }

    @Test
    void resetOnLoginAsksForTheData()
    {
        book();
        NetBulkSync.sendReset(alice, true, true);

        deliver();

        assertEquals(0, QuestDatabase.INSTANCE.size());
        assertEquals(1, fromAlice.size());
    }

    @Test
    void clientRequestsReachTheServer()
    {
        book();
        QuestDatabase.INSTANCE.getValue(2).getRewards().removeID(0);
        QuestDatabase.INSTANCE.getValue(2).readFromNBT(nbt("{'properties:10': {'betterquesting:10': {}}, 'tasks:9': {'0:10': {'taskID:8': 'bq_standard:checkbox', 'index:3': 0}}, "
                + "'rewards:9': {'0:10': {'rewardID:8': 'bq_standard:choice', 'index:3': 0, 'choices:9': {'0:10': " + stack("minecraft:stick", 1) + "}}}}"));

        NetTaskCheckbox.requestClick(2, 0);
        NetRewardChoice.requestChoice(2, 0, 0);
        fromAlice.forEach((frame) -> registry.receive(alice, frame));
        fromAlice.clear();
        QuestDatabase.INSTANCE.getValue(2).update(alice);
        NetQuestAction.requestDetect(new int[]{2});
        NetQuestAction.requestClaim(new int[]{2});
        fromAlice.forEach((frame) -> registry.receive(alice, frame));

        assertTrue(QuestDatabase.INSTANCE.getValue(2).hasClaimed(ALICE));
        assertEquals(1, alice.inventory.count("minecraft:stick"));

        ((RewardChoice)QuestDatabase.INSTANCE.getValue(2).getRewards().getValue(0)).setSelection(ALICE, -1);
        deliver(); // The echo of the choice
        assertEquals(0, ((RewardChoice)QuestDatabase.INSTANCE.getValue(2).getRewards().getValue(0)).getSelecton(ALICE));
    }

    @ParameterizedTest
    @CsvSource({"junk", "empty", "long", "huge"})
    void badFramesFromTheServerAreDropped(String kind) throws IOException
    {
        NBTTagCompound huge = new NBTTagCompound();
        huge.setInteger("size", Integer.MAX_VALUE);
        huge.setByteArray("data", new byte[10]);
        byte[] frame = switch(kind)
        {
            case "junk" -> new byte[]{10, 0, 0, 9, 9, 9};
            case "empty" -> new byte[0];
            case "long" -> new byte[100_000];
            default -> PacketAssembly.encode(huge);
        };
        registry.receiveFromServer(frame);
        assertEquals(0, PacketAssembly.FROM_SERVER.openCount());

        QuestSettings.INSTANCE.setProperty(NativeProps.PACK_NAME, "after");
        NetSettingSync.sendSync(alice);
        QuestSettings.INSTANCE.reset();
        deliver();
        assertEquals("after", QuestSettings.INSTANCE.getProperty(NativeProps.PACK_NAME));
    }
}

package betterquesting;

import bq_standard.handlers.LootSaveLoad;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import betterquesting.api.storage.BQ_Settings;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.utils.BigItemStack;
import betterquesting.api.utils.ItemComparison;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.mc.EnumHand;
import betterquesting.compat.mc.Item;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.items.ItemExtraLife;
import betterquesting.items.QuestItems;
import betterquesting.network.ClientEvents;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.storage.LifeDatabase;
import betterquesting.storage.QuestSettings;
import bq_standard.items.ItemLootChest;
import bq_standard.rewards.loot.LootGroup;
import bq_standard.rewards.loot.LootRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.*;

import static betterquesting.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class LootChestTest
{
    private final Fakes.Player alice = new Fakes.Player(ALICE, "alice");

    /** Rolls the same number every time. */
    private static Random always(float value)
    {
        return new Random()
        {
            @Override
            public float nextFloat() { return value; }
        };
    }

    @BeforeEach
    void setUp()
    {
        Fixtures.setUp();
        captureLogs();
        // Items of "gone" are mods that are not there
        ItemResolver.setInstance(new ItemResolver()
        {
            @Override
            protected List<ItemStack> translate(ItemStack saved)
            {
                return saved.getItem().getRegistryName().startsWith("gone:") ? Collections.emptyList() : super.translate(saved);
            }
        });
    }

    @AfterEach
    void tearDown()
    {
        ItemResolver.setInstance(new ItemResolver());
        LootRegistry.INSTANCE.reset();
    }

    private static String items(String... ids)
    {
        StringBuilder out = new StringBuilder();
        for(int i = 0; i < ids.length; i++)
        {
            if(i > 0) out.append(',');
            out.append("'").append(i).append(":10': {'id:8': '").append(ids[i]).append("', 'Count:3': 2, 'Damage:2': 0, 'OreDict:8': ''}");
        }
        return out.toString();
    }

    private static String entry(int id, int weight, String... ids)
    {
        return "'" + id + ":10': {'ID:3': " + id + ", 'weight:3': " + weight + ", 'items:9': {" + items(ids) + "}}";
    }

    private static String group(int id, String name, int weight, String... entries)
    {
        return "'" + id + ":10': {'ID:3': " + id + ", 'name:8': '" + name + "', 'weight:3': " + weight + ", 'rewards:9': {" + String.join(",", entries) + "}}";
    }

    private static void loot(String... groups)
    {
        LootRegistry.INSTANCE.readFromNBT(nbt("{'groups:9': {" + String.join(",", groups) + "}}"), false);
    }

    private boolean open(int damage, float roll)
    {
        return ItemLootChest.onItemRightClick(alice, EnumHand.MAIN_HAND, damage, new NBTTagCompound(), always(roll));
    }

    private static final float NEARLY_ONE = 0.9999F;

    /** Groups of weight 10, 30 and 60 are sorted lightest first. The roll is a quarter chance and three of rarity. */
    @ParameterizedTest
    @CsvSource({
            "0, 0, light", "0, 0.4, light", "0, 0.41, middle", "0, 0.9999, middle",
            "0.5, 0, middle", "0.5, 0.09, middle", "0.5, 0.11, heavy",
            "1, 0, heavy", "1, 0.9999, heavy"})
    void rarityPicksTheGroup(float rarity, float roll, String expected)
    {
        loot(group(0, "heavy", 60, entry(0, 1, "minecraft:stick")), group(1, "light", 10, entry(0, 1, "minecraft:stick")),
                group(2, "middle", 30, entry(0, 1, "minecraft:stick")));
        assertEquals(expected, LootRegistry.INSTANCE.getWeightedGroup(rarity, always(roll)).name);
    }

    @ParameterizedTest
    @CsvSource({"0, minecraft:apple", "0.25, minecraft:apple", "0.26, minecraft:stick", "0.9999, minecraft:stick"})
    void weightPicksTheEntry(float roll, String expected)
    {
        loot(group(0, "g", 1, entry(0, 1, "minecraft:apple"), entry(1, 3, "minecraft:stick")));
        assertTrue(open(0, roll));
        assertEquals(2, alice.inventory.count(expected));
    }

    @Test
    void itemsWithoutAMatchAreLeftOutOfTheRoll()
    {
        loot(group(0, "g", 1, entry(0, 1000, "gone:thing"), entry(1, 1, "minecraft:apple", "gone:part"), entry(2, 3, "minecraft:stick")),
                group(1, "nothing here", 1000, entry(0, 1, "gone:thing")));
        LootGroup group = LootRegistry.INSTANCE.getValue(0);
        int apples = 0;
        Random random = new Random(1);

        for(int i = 0; i < 4000; i++)
        {
            List<BigItemStack> rolled = group.getRandomReward(random, (s) -> !ItemResolver.getInstance().resolve(s.getBaseStack()).isEmpty());
            assertEquals(1, rolled.size());
            if(rolled.get(0).getBaseStack().getItem().getRegistryName().equals("minecraft:apple")) apples++;
        }

        assertEquals(1000, apples, 100);
        // The group without anything is never picked, even at the rarity it would fill
        assertTrue(open(100, NEARLY_ONE));
        assertEquals(2, alice.inventory.count("minecraft:stick"));
    }

    @ParameterizedTest
    @CsvSource({"no groups", "a group without entries", "nothing that exists"})
    void aChestWithNothingInItIsKept(String setup)
    {
        if(setup.equals("nothing that exists")) loot(group(0, "g", 1, entry(0, 1, "gone:thing")));
        else if(setup.equals("a group without entries")) loot(group(0, "empty", 1));
        else loot();

        for(int damage : new int[]{0, 50, 100, 101})
        {
            assertFalse(ItemLootChest.onItemRightClick(alice, EnumHand.MAIN_HAND, damage, new NBTTagCompound()));
        }

        assertEquals(Collections.nCopies(4, "bq_standard.loot.nothing"), alice.messages);
        assertTrue(alice.sounds.isEmpty());
    }

    @Test
    void aFixedListGivesEverythingThatExists()
    {
        NBTTagCompound tag = nbt("{'fixedLootName:8': 'Set', 'fixedLootList:9': {" + items("minecraft:apple", "gone:thing", "minecraft:stick") + "}}");
        assertTrue(ItemLootChest.onItemRightClick(alice, EnumHand.MAIN_HAND, 104, tag));
        assertEquals(2, alice.inventory.count("minecraft:apple"));
        assertEquals(2, alice.inventory.count("minecraft:stick"));
        assertFalse(ItemLootChest.onItemRightClick(alice, EnumHand.MAIN_HAND, 104, new NBTTagCompound()));
    }

    @Test
    void theOtherHandAndTheEditChestDoNothing()
    {
        loot(group(0, "g", 1, entry(0, 1, "minecraft:apple")));
        assertFalse(ItemLootChest.onItemRightClick(alice, EnumHand.OFF_HAND, 50, new NBTTagCompound()));
        assertFalse(ItemLootChest.onItemRightClick(alice, EnumHand.MAIN_HAND, 102, new NBTTagCompound()));
        assertTrue(alice.messages.isEmpty());
        assertEquals(0, alice.inventory.count("minecraft:apple"));
    }

    @Test
    void aClientWithoutTheModGetsAMessageAndASound()
    {
        loot(group(0, "Finds", 1, entry(0, 1, "minecraft:apple")));
        assertTrue(open(0, 0));
        assertEquals(List.of("bq_standard.loot.won"), alice.messages);
        assertArrayEquals(new Object[]{"Finds", "2x minecraft:apple"}, alice.args);
        assertEquals(List.of("minecraft:block.chest.open"), alice.sounds);
    }

    @Test
    void aClientWithTheModGetsTheWindow()
    {
        loot(group(0, "Finds", 1, entry(0, 1, "minecraft:apple")));
        List<String> seen = new ArrayList<>();
        PacketTypeRegistry.INSTANCE.initClient();
        PacketTypeRegistry.INSTANCE.setClientEvents(new ClientEvents()
        {
            @Override
            public void loot(String title, List<BigItemStack> rewards)
            {
                for(BigItemStack stack : rewards) seen.add(title + " " + stack.stackSize + " " + stack.getBaseStack().getItem().getRegistryName());
            }
        });
        PacketSender.INSTANCE.setTransport((player, frame) -> PacketTypeRegistry.INSTANCE.receiveFromServer(frame));
        alice.questClient = true;

        try
        {
            assertTrue(open(0, 0));
        } finally
        {
            PacketSender.INSTANCE.setTransport(null);
            PacketTypeRegistry.INSTANCE.setClientEvents(null);
            PacketTypeRegistry.INSTANCE.resetClient();
        }

        assertEquals(List.of("Finds 2 minecraft:apple"), seen);
        assertTrue(alice.messages.isEmpty());
        assertTrue(alice.sounds.isEmpty());
    }

    // === Extra lives ===

    @ParameterizedTest
    @CsvSource({
            "false, 1, 0, false, 1, betterquesting.msg.heart_disabled",
            "true, 1, 0, true, 2, betterquesting.gui.remaining_lives",
            "true, 10, 0, false, 10, betterquesting.gui.full_lives",
            "true, 1, 1, false, 1, ''",
            "true, 1, 2, false, 1, ''"})
    void extraLife(boolean hardcore, int lives, int damage, boolean used, int after, String message)
    {
        QuestSettings.INSTANCE.setProperty(NativeProps.HARDCORE, hardcore);
        QuestSettings.INSTANCE.setProperty(NativeProps.LIVES_MAX, 10);
        LifeDatabase.INSTANCE.setLives(ALICE, lives);
        assertEquals(used, ItemExtraLife.onItemRightClick(alice, EnumHand.MAIN_HAND, damage));
        assertEquals(after, LifeDatabase.INSTANCE.getLives(ALICE));
        assertEquals(message.isEmpty() ? List.of() : List.of(message), alice.messages);
    }

    // === The items ===

    private static ItemStack saved(String id, int damage, String tag)
    {
        ItemStack stack = new ItemStack(new Item(id), 1, damage);
        if(tag != null) stack.setTagCompound(nbt(tag));
        return stack;
    }

    @ParameterizedTest
    @CsvSource({
            "bq_standard:loot_chest, 50, minecraft:chest, Loot Chest, false",
            "bq_standard:loot_chest, 102, minecraft:chest, Loot Chest, true",
            "betterquesting:extra_life, 0, minecraft:heart_of_the_sea, item.betterquesting.extra_life.full.name, true",
            "betterquesting:extra_life, 1, minecraft:heart_of_the_sea, item.betterquesting.extra_life.half.name, false",
            "betterquesting:extra_life, 2, minecraft:heart_of_the_sea, item.betterquesting.extra_life.quarter.name, false"})
    void itemsAreOrdinaryItemsWithATag(String id, int damage, String base, String name, boolean glint)
    {
        ItemStack live = QuestItems.toLive(saved(id, damage, null), (key) -> key.equals("item.bq_standard.loot_chest.name") ? "Loot Chest" : key);
        assertEquals(base, live.getItem().getRegistryName());
        assertEquals(0, live.getItemDamage());
        assertTrue(QuestItems.isQuestItem(live));
        assertEquals(damage, Math.max(QuestItems.lootChest(live), QuestItems.extraLife(live)));
        assertTrue(live.getTagCompound().getCompoundTag("display").getString("Name").contains(name));
        assertFalse(live.getTagCompound().getCompoundTag("display").hasKey("Lore"));
        assertEquals(glint, live.getTagCompound().hasKey("Enchantments"));
    }

    @Test
    void aTooltipOnlyWhereTheOriginalHadOne()
    {
        ItemStack live = QuestItems.toLive(saved("bq_standard:loot_chest", 75, "{'hideLootInfo:1': 1}"),
                (key) -> key.equals("bq_standard.tooltip.loot_chest") ? "Rarity: %s" : key);
        assertTrue(live.getTagCompound().getCompoundTag("display").getTagList("Lore", 8).getStringTagAt(0).contains("Rarity: 75%"));
    }

    @Test
    void aLootChestIsNotAChest()
    {
        ItemStack chest = saved("minecraft:chest", 0, null);
        ItemStack lootChest = QuestItems.toLive(saved("bq_standard:loot_chest", 50, null), (key) -> key);
        ItemStack other = QuestItems.toLive(saved("bq_standard:loot_chest", 75, null), (key) -> key);

        assertFalse(ItemComparison.StackMatch(chest, lootChest, false, false));
        assertFalse(ItemComparison.StackMatch(lootChest, chest, false, false));
        assertFalse(ItemComparison.StackMatch(other, lootChest, false, false));
        assertTrue(ItemComparison.StackMatch(lootChest, lootChest.copy(), true, false));
    }

    @Test
    void thePlaceholderOfTheOriginalStandsForItsItem()
    {
        ItemStack placeholder = saved("betterquesting:placeholder", 0, "{'orig_id:8': 'minecraft:wool', 'orig_meta:3': 4}");
        ItemStack live = ItemResolver.getInstance().resolve(placeholder).get(0);
        assertEquals("minecraft:wool", live.getItem().getRegistryName());
        assertEquals(4, live.getItemDamage());
        assertTrue(ItemResolver.getInstance().resolve(saved("betterquesting:placeholder", 0, "{'orig_id:8': 'gone:thing'}")).isEmpty());
    }

    /** A server that ran before the pack had loot still takes the pack's loot afterwards. */
    @Test
    void noLootLeavesNoFile(@TempDir Path dir) throws IOException
    {
        Path world = Files.createDirectories(dir.resolve("world"));
        String before = BQ_Settings.defaultDir;
        BQ_Settings.defaultDir = dir.toString();

        try
        {
            LootSaveLoad.INSTANCE.LoadLoot(world.toFile());
            LootSaveLoad.INSTANCE.SaveLoot();
            assertFalse(Files.exists(world.resolve("QuestLoot.json")));

            Files.writeString(dir.resolve("DefaultLoot.json"), "{\"groups:9\":{\"0:10\":{\"ID:3\":0,\"name:8\":\"Common\",\"weight:3\":1,\"rewards:9\":{}}}}");
            LootSaveLoad.INSTANCE.LoadLoot(world.toFile());
            assertEquals(1, LootRegistry.INSTANCE.size());
            LootSaveLoad.INSTANCE.SaveLoot();
            assertTrue(Files.exists(world.resolve("QuestLoot.json")));
        } finally
        {
            LootSaveLoad.INSTANCE.UnloadLoot();
            BQ_Settings.defaultDir = before;
        }
    }
}

package betterquesting.gametest;

import betterquesting.api.enums.EnumLogic;
import betterquesting.api.enums.EnumPartyStatus;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.party.IParty;
import betterquesting.api.utils.NBTConverter;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.server.LiveItemResolver;
import betterquesting.server.ServerBridge;
import betterquesting.server.Stacks;
import betterquesting.server.Version;
import betterquesting.handlers.SaveLoadHandler;
import betterquesting.network.PacketAssembly;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.party.PartyManager;
import betterquesting.storage.QuestSettings;
import betterquesting.storage.LifeDatabase;
import bq_standard.rewards.loot.LootRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.AABB;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * All tests share the server's one quest book, so each runs in a single tick and starts from an empty book. All quests
 * here are invented.
 */
public final class QuestGameTests implements TestVersion
{
    private static final class World
    {
        final GameTestHelper test;
        final List<ServerPlayer> players = new ArrayList<>();
        final ServerPlayer player;

        World(GameTestHelper test)
        {
            this.test = test;
            this.player = join();
        }

        ServerPlayer join()
        {
            ServerPlayer p = test.makeMockServerPlayerInLevel();
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            players.add(p);
            return p;
        }
    }

    private interface Body
    {
        void run(World world) throws Exception;
    }

    private static void with(GameTestHelper test, Body body)
    {
        SaveLoadHandler.INSTANCE.loadDatabases(worldDir(test));
        QuestDatabase.INSTANCE.reset();
        PartyManager.INSTANCE.reset();
        LootRegistry.INSTANCE.reset();
        QuestSettings.INSTANCE.setProperty(NativeProps.EDIT_MODE, false);
        QuestSettings.INSTANCE.setProperty(NativeProps.HARDCORE, false);
        World world = new World(test);

        try
        {
            body.run(world);
        } catch(RuntimeException | Error e)
        {
            throw e;
        } catch(Exception e)
        {
            throw new IllegalStateException(e);
        } finally
        {
            world.players.forEach((p) -> test.getLevel().getServer().getPlayerList().remove(p));
            LootRegistry.INSTANCE.reset();
        }

        test.succeed();
    }

    private static File worldDir(GameTestHelper test)
    {
        return test.getLevel().getServer().getWorldPath(LevelResource.ROOT).toFile();
    }

    // === Making quests ===

    private static NBTTagCompound nbt(String text)
    {
        JsonObject json = JsonParser.parseString(text.replace('\'', '"')).getAsJsonObject();
        return NBTConverter.JSONtoNBT_Object(json, new NBTTagCompound(), true);
    }

    private static IQuest add(int id, String tasks, String rewards)
    {
        IQuest quest = QuestDatabase.INSTANCE.createNew(id);
        quest.readFromNBT(nbt("{'properties:10': {'betterquesting:10': {'name:8': 'Invented'}}, 'tasks:9': {" + tasks + "}, 'rewards:9': {" + rewards + "}}"));
        return quest;
    }

    private static String item(String id, int count, int damage)
    {
        return "{'id:8': '" + id + "', 'Count:3': " + count + ", 'Damage:2': " + damage + ", 'OreDict:8': ''}";
    }

    private static String item(String id, int count)
    {
        return item(id, count, 0);
    }

    private static String task(String type, String body)
    {
        return "'0:10': {'taskID:8': 'bq_standard:" + type + "', 'index:3': 0" + (body.isEmpty() ? "" : ", " + body) + "}";
    }

    private static String reward(int index, String type, String body)
    {
        return "'" + index + ":10': {'rewardID:8': 'bq_standard:" + type + "', 'index:3': " + index + ", " + body + "}";
    }

    private static final String CHECKBOX = task("checkbox", "");
    private static final String APPLES = reward(0, "item", "'rewards:9': {'0:10': " + item("minecraft:apple", 3) + "}");

    private static String retrieval(boolean consume, String items)
    {
        return task("retrieval", "'consume:1': " + (consume ? 1 : 0) + ", 'requiredItems:9': {" + items + "}");
    }

    // === Acting ===

    /** As a client would: the message split, encoded and handed to the server. */
    private static void send(ServerPlayer player, String id, String payload)
    {
        NBTTagCompound tag = nbt(payload);
        tag.setString("ID", id);

        try
        {
            for(NBTTagCompound part : PacketAssembly.splitPacket(tag))
            {
                PacketTypeRegistry.INSTANCE.receive(ServerBridge.get().wrap(player), PacketAssembly.encode(part));
            }
        } catch(IOException e)
        {
            throw new IllegalStateException(e);
        }
    }

    private static void detect(ServerPlayer player, int quest)
    {
        send(player, "betterquesting:quest_action", "{'action:3': 1, 'questIDs:11': [" + quest + "]}");
    }

    private static void claim(ServerPlayer player, int quest)
    {
        send(player, "betterquesting:quest_action", "{'action:3': 0, 'questIDs:11': [" + quest + "]}");
    }

    private static void check(ServerPlayer player, int quest)
    {
        send(player, "bq_standard:task_checkbox", "{'questID:3': " + quest + ", 'taskID:3': 0}");
    }

    /** Lets the quest rules run, which look every few seconds. */
    private static void pass(int ticks)
    {
        for(int i = 0; i < ticks; i++) ServerBridge.get().tick();
    }

    private static int count(ServerPlayer player, net.minecraft.world.item.Item item)
    {
        return player.getInventory().countItem(item);
    }

    private static boolean complete(ServerPlayer player, int quest)
    {
        return QuestDatabase.INSTANCE.getValue(quest).isComplete(player.getUUID());
    }

    private static boolean claimed(ServerPlayer player, int quest)
    {
        return QuestDatabase.INSTANCE.getValue(quest).hasClaimed(player.getUUID());
    }

    private static boolean taskDone(ServerPlayer player, int quest)
    {
        return QuestDatabase.INSTANCE.getValue(quest).getTasks().getValue(0).isComplete(player.getUUID());
    }

    /** The quest is open, is followed through the player's ticks, and ends complete. */
    private static void finishes(World world, int quest, String what)
    {
        pass(60);
        world.test.assertTrue(complete(world.player, quest), what);
    }

    private static void begin()
    {
        pass(200); // The list of quests a player has open is refreshed every 200 ticks
    }

    // === Tasks ===

    @GameTest(template = EMPTY_STRUCTURE)
    public void retrievalWithoutConsuming(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, retrieval(false, "'0:10': " + item("minecraft:stone", 5)), "");
            begin();
            w.player.getInventory().add(new ItemStack(Items.STONE, 7));
            finishes(w, 0, "held items complete the quest by themselves");
            test.assertTrue(count(w.player, Items.STONE) == 7, "nothing is taken");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void retrievalWithConsuming(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, retrieval(true, "'0:10': " + item("minecraft:stone", 5)), "");
            begin();
            w.player.getInventory().add(new ItemStack(Items.STONE, 7));
            pass(60);
            test.assertTrue(count(w.player, Items.STONE) == 7, "nothing is taken until asked");
            detect(w.player, 0);
            finishes(w, 0, "submitting completes the quest");
            test.assertTrue(count(w.player, Items.STONE) == 2, "five are taken");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void oldItemsBecomeCurrentOnes(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, retrieval(true, "'0:10': " + item("minecraft:wool", 1, 14) + ", '1:10': " + item("minecraft:planks", 1, 32767)
                    + ", '2:10': {'id:8': 'minecraft:diamond_sword', 'Count:3': 1, 'Damage:2': 0, 'OreDict:8': '', 'tag:10': {'ench:9': {'0:10': {'id:2': 16, 'lvl:2': 2}}}}"), "");
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            TestVersion.enchant(test, sword, "minecraft:sharpness", 2);
            w.player.getInventory().add(new ItemStack(Items.WHITE_WOOL));
            w.player.getInventory().add(new ItemStack(Items.RED_WOOL));
            w.player.getInventory().add(new ItemStack(Items.BIRCH_PLANKS));
            w.player.getInventory().add(new ItemStack(Items.DIAMOND_SWORD));
            detect(w.player, 0);
            test.assertTrue(!taskDone(w.player, 0), "a sword without the enchantment does not count");
            w.player.getInventory().add(sword);
            detect(w.player, 0);
            test.assertTrue(taskDone(w.player, 0), "red wool, any planks and the enchanted sword");
            test.assertTrue(count(w.player, Items.WHITE_WOOL) == 1 && count(w.player, Items.RED_WOOL) == 0, "only red wool is taken");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mappedModItems(GameTestHelper test)
    {
        ItemResolver before = ItemResolver.getInstance();

        try
        {
            ItemResolver.setInstance(LiveItemResolver.parse(JsonParser.parseString(
                    "{\"items\": [{\"from\": \"old:gem\", \"damage\": 3, \"to\": \"minecraft:emerald\"}]}").getAsJsonObject(), new File("mapping")));
            with(test, (w) -> {
                add(0, retrieval(true, "'0:10': " + item("old:gem", 1, 3)), APPLES);
                w.player.getInventory().add(new ItemStack(Items.EMERALD));
                detect(w.player, 0);
                test.assertTrue(taskDone(w.player, 0), "the mapped item counts");
            });
        } finally
        {
            ItemResolver.setInstance(before);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void itemsMappedByTheirTag(GameTestHelper test)
    {
        ItemResolver before = ItemResolver.getInstance();

        try
        {
            ItemResolver.setInstance(LiveItemResolver.parse(JsonParser.parseString("{\"items\": ["
                    + "{\"from\": \"old:cube\", \"to\": \"minecraft:coal\"},"
                    + "{\"from\": \"old:cube\", \"tag\": {\"tier\": 1}, \"to\": \"minecraft:emerald\", \"dropTag\": true}]}").getAsJsonObject(), new File("mapping")));
            with(test, (w) -> {
                add(0, retrieval(true, "'0:10': {'id:8': 'old:cube', 'Count:3': 1, 'Damage:2': 0, 'OreDict:8': '', 'tag:10': {'tier:3': 1, 'data:10': {'owner:3': 4}}}"), "");
                add(1, retrieval(true, "'0:10': " + item("old:cube", 1)), "");
                ItemStack emerald = new ItemStack(Items.EMERALD);
                TestVersion.mark(emerald, "energy", new CompoundTag()); // What a live item keeps does not matter either
                w.player.getInventory().add(emerald);
                detect(w.player, 1);
                test.assertTrue(!taskDone(w.player, 1), "another tier does not count");
                detect(w.player, 0);
                test.assertTrue(taskDone(w.player, 0), "the tier counts, and the rest of the old tag is not asked for");
                w.player.getInventory().add(new ItemStack(Items.COAL));
                detect(w.player, 1);
                test.assertTrue(taskDone(w.player, 1), "without the tag it is the plain one");
            });
        } finally
        {
            ItemResolver.setInstance(before);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void unknownItemsAreRefused(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, retrieval(false, "'0:10': " + item("absent:thing", 1)), "");
            add(1, CHECKBOX, APPLES + ", " + reward(1, "item", "'rewards:9': {'0:10': " + item("absent:thing", 1) + "}"));
            w.player.getInventory().add(new ItemStack(Items.STONE));
            detect(w.player, 0);
            test.assertTrue(!taskDone(w.player, 0), "an unknown item is never found");
            check(w.player, 1);
            begin();
            finishes(w, 1, "the checkbox completes");
            claim(w.player, 1);
            test.assertTrue(!claimed(w.player, 1), "the claim is refused");
            test.assertTrue(count(w.player, Items.APPLE) == 0, "no part of it is paid");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void checkbox(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, CHECKBOX, "");
            begin();
            test.assertTrue(!complete(w.player, 0), "not before it is checked");
            check(w.player, 0);
            finishes(w, 0, "checked");
        });
    }

    private static void kill(World w, EntityType<?> type)
    {
        var mob = w.test.spawn((EntityType<net.minecraft.world.entity.Mob>)type, new BlockPos(1, 2, 1));
        mob.hurt(w.player.damageSources().playerAttack(w.player), 1000F);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void hunt(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, task("hunt", "'target:8': 'minecraft:zombie', 'required:3': 2, 'subtypes:1': 0, 'ignoreNBT:1': 1"), "");
            add(1, task("hunt", "'target:8': 'minecraft:zombie', 'required:3': 1, 'subtypes:1': 1, 'ignoreNBT:1': 1"), "");
            begin();
            kill(w, EntityType.HUSK);
            test.assertTrue(!taskDone(w.player, 0) && taskDone(w.player, 1), "a husk is only a kind of zombie");
            kill(w, EntityType.SKELETON);
            kill(w, EntityType.ZOMBIE);
            test.assertTrue(!taskDone(w.player, 0), "one of two");
            kill(w, EntityType.ZOMBIE);
            finishes(w, 0, "two zombies");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void location(GameTestHelper test)
    {
        with(test, (w) -> {
            BlockPos at = w.player.blockPosition();
            add(0, task("location", "'posX:3': " + at.getX() + ", 'posY:3': " + (at.getY() + 100) + ", 'posZ:3': " + at.getZ() + ", 'dimension:3': 0, 'range:3': 5"), "");
            begin();
            test.assertTrue(!complete(w.player, 0), "too far away");
            w.player.teleportTo(at.getX(), at.getY() + 100, at.getZ());
            pass(100);
            finishes(w, 0, "arrived");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void experience(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, task("xp", "'amount:3': 2, 'isLevels:1': 1, 'consume:1': 1"), "");
            w.player.setExperienceLevels(5);
            detect(w.player, 0);
            test.assertTrue(taskDone(w.player, 0), "handed in");
            test.assertTrue(w.player.experienceLevel < 5 && w.player.experienceLevel >= 3, "the experience is taken");
        });
    }

    private static void craftPlanks(ServerPlayer player, ClickType click)
    {
        player.inventoryMenu.getSlot(1).set(new ItemStack(Items.OAK_LOG));
        player.inventoryMenu.slotsChanged(player.inventoryMenu.getCraftSlots());
        player.inventoryMenu.clicked(0, 0, click, player);
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void crafting(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, task("crafting", "'requiredItems:9': {'0:10': " + item("minecraft:planks", 8, 0) + "}"), "");
            begin();
            craftPlanks(w.player, ClickType.PICKUP);
            test.assertTrue(!taskDone(w.player, 0), "four of eight");
            craftPlanks(w.player, ClickType.QUICK_MOVE);
            finishes(w, 0, "crafted by click and by shift click");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void smeltingAndAnvil(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, task("crafting", "'allowSmelt:1': 1, 'requiredItems:9': {'0:10': " + item("minecraft:iron_ingot", 2) + "}"), "");
            add(1, task("crafting", "'allowAnvil:1': 1, 'requiredItems:9': {'0:10': " + item("minecraft:stick", 1) + "}"), "");
            begin();
            BlockPos pos = new BlockPos(1, 2, 1);
            test.setBlock(pos, Blocks.FURNACE);
            FurnaceBlockEntity furnace = (FurnaceBlockEntity)test.getBlockEntity(pos);
            furnace.setItem(2, new ItemStack(Items.IRON_INGOT, 2));
            w.player.openMenu(furnace);
            w.player.containerMenu.clicked(2, 0, ClickType.QUICK_MOVE, w.player);
            w.player.closeContainer();
            test.assertTrue(taskDone(w.player, 0), "smelted");
            new AnvilMenu(1, w.player.getInventory()).getSlot(2).onTake(w.player, new ItemStack(Items.STICK));
            test.assertTrue(taskDone(w.player, 1), "from the anvil");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void blockBreakAndUse(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, task("block_break", "'blocks:9': {'0:10': {'blockID:8': 'minecraft:log', 'meta:3': -1, 'oreDict:8': '', 'amount:3': 1, 'nbt:10': {}}}"), "");
            add(1, task("interact_item", "'requiredUses:3': 1, 'onInteract:1': 1, 'allowMainHand:1': 1, 'item:10': " + item("minecraft:stick", 1)
                    + ", 'block:10': {'blockID:8': 'minecraft:stone', 'meta:3': 0, 'oreDict:8': '', 'nbt:10': {}}"), "");
            add(2, task("interact_entity", "'requiredUses:3': 1, 'onHit:1': 1, 'allowMainHand:1': 1, 'targetID:8': 'minecraft:cow', 'ignoreTargetNBT:1': 1, 'item:10': " + item("minecraft:air", 1)), "");
            begin();
            BlockPos log = new BlockPos(1, 2, 1), stone = new BlockPos(2, 2, 1);
            test.setBlock(log, Blocks.BIRCH_LOG);
            test.setBlock(stone, Blocks.STONE);
            w.player.gameMode.destroyBlock(test.absolutePos(log));
            test.assertTrue(taskDone(w.player, 0), "broke a log of any kind");
            w.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            BlockPos at = test.absolutePos(stone);
            w.player.gameMode.useItemOn(w.player, w.player.serverLevel(), w.player.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            test.assertTrue(taskDone(w.player, 1), "used a stick on stone");
            var cow = test.spawn(EntityType.COW, new BlockPos(1, 2, 2));
            TestVersion.attack(w.player, cow);
            test.assertTrue(taskDone(w.player, 2), "hit a cow");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void otherTasks(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, task("tame", "'target:8': 'minecraft:wolf', 'required:3': 1, 'ignoreNBT:1': 1"), "");
            add(1, task("advancement", "'advancement_id:8': 'minecraft:story/root'"), "");
            add(2, task("meeting", "'target:8': 'minecraft:villager', 'range:3': 8, 'amount:3': 1, 'ignoreNBT:1': 1"), "");
            add(3, task("scoreboard", "'scoreName:8': 'invented', 'type:8': 'dummy', 'target:3': 0, 'operation:8': 'MORE_OR_EQUAL'"), "");
            add(4, task("fluid", "'consume:1': 1, 'requiredFluids:9': {'0:10': {'FluidName:8': 'water', 'Amount:3': 1000}}"), "");
            begin();
            test.spawn(EntityType.WOLF, new BlockPos(1, 2, 1)).tame(w.player);
            test.assertTrue(taskDone(w.player, 0), "tamed");
            var root = test.getLevel().getServer().getAdvancements().get(Version.id("minecraft:story/root"));
            root.value().criteria().keySet().forEach((c) -> w.player.getAdvancements().award(root, c));
            test.assertTrue(taskDone(w.player, 1), "advancement");
            var villager = test.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 1));
            villager.setPos(w.player.position());
            pass(60);
            test.assertTrue(taskDone(w.player, 2), "met a villager");
            test.assertTrue(taskDone(w.player, 3), "score reached");
            w.player.getInventory().add(new ItemStack(Items.WATER_BUCKET));
            detect(w.player, 4);
            test.assertTrue(taskDone(w.player, 4) && count(w.player, Items.BUCKET) == 1, "the water is taken and the bucket left");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void itemTable(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, retrieval(false, "'0:10': " + item("minecraft:wool", 1, 14) + ", '1:10': " + item("minecraft:stone", 64)
                    + ", '2:10': " + item("absent:thing", 1)), "");
            add(1, CHECKBOX, reward(0, "item", "'rewards:9': {'0:10': " + item("minecraft:stone", 1) + ", '1:10': " + item("minecraft:planks", 1, 32767) + "}"));
            betterquesting.network.ItemTable.read(betterquesting.network.handlers.NetItemTable.build());
            test.assertTrue(live("minecraft:wool", 14).equals(List.of("minecraft:red_wool")), "renamed");
            test.assertTrue(live("minecraft:stone", 0).equals(List.of("minecraft:stone")), "unchanged");
            test.assertTrue(live("absent:thing", 0).isEmpty(), "unknown");
            test.assertTrue(live("minecraft:planks", 32767).size() == 6, "any planks of the six there were");
        });
    }

    private static List<String> live(String id, int damage)
    {
        var saved = new betterquesting.compat.mc.ItemStack(nbt(item(id, 1, damage)));
        return betterquesting.network.ItemTable.live(saved).stream().map((tag) -> tag.getString("id")).toList();
    }

    // === The mod's items ===

    /** One group with one entry: two of an item. */
    private static void loot(String id)
    {
        LootRegistry.INSTANCE.readFromNBT(nbt("{'groups:9': {'0:10': {'ID:3': 0, 'name:8': 'Invented finds', 'weight:3': 1, 'rewards:9': {"
                + "'0:10': {'ID:3': 0, 'weight:3': 1, 'items:9': {'0:10': " + item(id, 2) + "}}}}}}"), false);
    }

    private static String modItem(String id, int damage, String tag)
    {
        return "{'id:8': '" + id + "', 'Count:3': 1, 'Damage:2': " + damage + ", 'OreDict:8': ''" + (tag == null ? "" : ", 'tag:10': " + tag) + "}";
    }

    private static final String LOOT_CHEST = modItem("bq_standard:loot_chest", 50, null);

    /** An item of the mod as it is in the game: an ordinary item with a tag. */
    private static ItemStack marked(net.minecraft.world.item.Item item, String domain, String name, int damage)
    {
        CompoundTag mark = new CompoundTag();
        mark.putInt(name, damage);
        ItemStack stack = new ItemStack(item);
        TestVersion.mark(stack, domain, mark);
        return stack;
    }

    private static ItemStack lootChest()
    {
        return marked(Items.CHEST, "bq_standard", "loot_chest", 50);
    }

    private static ItemStack heart(int damage)
    {
        return marked(Items.HEART_OF_THE_SEA, "betterquesting", "extra_life", damage);
    }

    private static void use(ServerPlayer player, InteractionHand hand)
    {
        player.gameMode.useItem(player, player.serverLevel(), player.getItemInHand(hand), hand);
    }

    private static InteractionResult useOn(ServerPlayer player, InteractionHand hand, BlockPos at)
    {
        return player.gameMode.useItemOn(player, player.serverLevel(), player.getItemInHand(hand), hand,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lootChestReward(GameTestHelper test)
    {
        with(test, (w) -> {
            loot("minecraft:apple");
            add(0, CHECKBOX, reward(0, "item", "'rewards:9': {'0:10': " + LOOT_CHEST + ", '1:10': " + LOOT_CHEST + "}"));
            ready(w, 0);
            claim(w.player, 0);
            test.assertTrue(claimed(w.player, 0), "claimed");
            test.assertTrue(count(w.player, Items.CHEST) == 2, "two loot chests");
            ItemStack chest = w.player.getInventory().getItem(0);
            test.assertTrue(chest.getHoverName().getString().equals("Loot Chest"), "named " + chest.getHoverName().getString());
            w.player.getInventory().selected = 0;
            use(w.player, InteractionHand.MAIN_HAND);
            test.assertTrue(count(w.player, Items.APPLE) == 2 && count(w.player, Items.CHEST) == 1, "opened one");
            use(w.player, InteractionHand.MAIN_HAND);
            test.assertTrue(count(w.player, Items.APPLE) == 2 && count(w.player, Items.CHEST) == 1, "two uses in one tick give one result");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lootChestIsNeverPlaced(GameTestHelper test)
    {
        with(test, (w) -> {
            BlockPos pos = new BlockPos(1, 2, 1);
            test.setBlock(pos, Blocks.STONE);
            BlockPos at = test.absolutePos(pos);

            loot("minecraft:apple");
            w.player.setItemInHand(InteractionHand.MAIN_HAND, lootChest());
            useOn(w.player, InteractionHand.MAIN_HAND, at);
            test.assertTrue(test.getLevel().getBlockState(at.above()).isAir(), "nothing is placed");
            test.assertTrue(count(w.player, Items.APPLE) == 2 && w.player.getMainHandItem().getItem() != Items.CHEST, "it is opened instead");
            // A client that saw nothing happen goes on to use the item
            w.player.setItemInHand(InteractionHand.MAIN_HAND, lootChest());
            use(w.player, InteractionHand.MAIN_HAND);
            test.assertTrue(count(w.player, Items.APPLE) == 2 && w.player.getMainHandItem().getCount() == 1, "the same click opens one");

            ServerPlayer other = w.join();
            other.setItemInHand(InteractionHand.OFF_HAND, lootChest());
            useOn(other, InteractionHand.OFF_HAND, at);
            use(other, InteractionHand.OFF_HAND);
            test.assertTrue(test.getLevel().getBlockState(at.above()).isAir() && other.getOffhandItem().getCount() == 1, "the other hand does nothing");

            loot("absent:thing");
            ServerPlayer third = w.join();
            third.setItemInHand(InteractionHand.MAIN_HAND, lootChest());
            useOn(third, InteractionHand.MAIN_HAND, at);
            use(third, InteractionHand.MAIN_HAND);
            test.assertTrue(test.getLevel().getBlockState(at.above()).isAir() && third.getMainHandItem().getCount() == 1, "an empty chest is kept");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fixedListsAndLootTables(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, CHECKBOX, reward(0, "item", "'rewards:9': {'0:10': " + modItem("bq_standard:loot_chest", 104,
                    "{'fixedLootName:8': 'Invented set', 'fixedLootList:9': {'0:10': " + item("minecraft:wool", 3, 14) + "}}") + "}"));
            ready(w, 0);
            claim(w.player, 0);
            w.player.getInventory().selected = 0;
            use(w.player, InteractionHand.MAIN_HAND);
            test.assertTrue(count(w.player, Items.RED_WOOL) == 3 && count(w.player, Items.CHEST) == 0, "the list, in current items");

            add(1, CHECKBOX, reward(0, "item", "'rewards:9': {'0:10': " + modItem("bq_standard:loot_chest", 103, null) + "}"));
            ServerPlayer other = w.join();
            check(other, 1);
            begin();
            pass(60);
            claim(other, 1);
            other.getInventory().selected = 0;
            use(other, InteractionHand.MAIN_HAND);
            test.assertTrue(count(other, Items.CHEST) == 0 && !other.getInventory().isEmpty(), "a dungeon's loot");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void questItemsAreNotTheItemsTheyAreMadeOf(GameTestHelper test)
    {
        with(test, (w) -> {
            // Crafting: a chest and a minecart make a chest minecart
            var menu = w.player.inventoryMenu;
            menu.getSlot(1).set(new ItemStack(Items.CHEST));
            menu.getSlot(2).set(new ItemStack(Items.MINECART));
            test.assertTrue(menu.getSlot(0).getItem().is(Items.CHEST_MINECART), "a chest does");
            menu.getSlot(1).set(lootChest());
            test.assertTrue(menu.getSlot(0).getItem().isEmpty(), "a loot chest does not");
            menu.getSlot(1).set(ItemStack.EMPTY);
            menu.getSlot(2).set(ItemStack.EMPTY);

            test.assertTrue(FurnaceBlockEntity.isFuel(new ItemStack(Items.CHEST)) && !FurnaceBlockEntity.isFuel(lootChest()), "no fuel");

            add(0, retrieval(true, "'0:10': " + item("minecraft:chest", 1)), "");
            w.player.getInventory().add(lootChest());
            detect(w.player, 0);
            test.assertTrue(!taskDone(w.player, 0) && count(w.player, Items.CHEST) == 1, "not submitted as a chest");

            // A dispenser facing a tamed donkey, which takes chests
            BlockPos pos = new BlockPos(1, 2, 1);
            test.setBlock(pos, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
            var donkey = test.spawn(EntityType.DONKEY, new BlockPos(2, 2, 1));
            donkey.tameWithName(w.player);
            DispenserBlockEntity dispenser = (DispenserBlockEntity)test.getBlockEntity(pos);
            dispenser.setItem(0, lootChest());
            BlockPos at = test.absolutePos(pos);
            test.getLevel().getBlockState(at).tick(test.getLevel(), at, test.getLevel().getRandom());
            test.assertTrue(dispenser.isEmpty() && !donkey.hasChest(), "not put on the donkey");
            test.assertTrue(test.getLevel().getBlockState(at.east()).isAir(), "not placed");
            var thrown = test.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3));
            test.assertTrue(thrown.size() == 1 && Stacks.ownTag(thrown.get(0).getItem()).contains("bq_standard"), "thrown out as it is");
            thrown.forEach(ItemEntity::discard);

            w.player.setItemInHand(InteractionHand.MAIN_HAND, lootChest());
            var result = TestVersion.interact(w.player, donkey);
            test.assertTrue(result == InteractionResult.FAIL, "nor by hand");
            donkey.discard();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void extraLife(GameTestHelper test)
    {
        with(test, (w) -> {
            QuestSettings.INSTANCE.setProperty(NativeProps.HARDCORE, true);
            LifeDatabase.INSTANCE.setLives(w.player.getUUID(), 1);
            w.player.setItemInHand(InteractionHand.MAIN_HAND, heart(1));
            use(w.player, InteractionHand.MAIN_HAND);
            test.assertTrue(LifeDatabase.INSTANCE.getLives(w.player.getUUID()) == 1 && w.player.getMainHandItem().getCount() == 1, "half a heart does nothing");
            ItemStack hearts = heart(0);
            hearts.setCount(2);
            w.player.setItemInHand(InteractionHand.MAIN_HAND, hearts);
            use(w.player, InteractionHand.MAIN_HAND);
            test.assertTrue(LifeDatabase.INSTANCE.getLives(w.player.getUUID()) == 2 && w.player.getMainHandItem().getCount() == 1, "a life for a heart");
        });
    }

    // === Rewards ===

    private static void ready(World w, int quest)
    {
        check(w.player, quest);
        begin();
        finishes(w, quest, "complete");
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void eachRewardType(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, CHECKBOX, APPLES + ", "
                    + reward(1, "xp", "'amount:3': 3, 'isLevels:1': 1") + ", "
                    + reward(2, "command", "'command:8': '/give VAR_NAME minecraft:diamond 2', 'viaPlayer:1': 0") + ", "
                    + reward(3, "recipe", "'recipes:8': 'minecraft:oak_planks'") + ", "
                    + reward(4, "scoreboard", "'score:8': 'invented_points', 'type:8': 'dummy', 'value:3': 4, 'relative:1': 1"));
            w.player.resetRecipes(test.getLevel().getServer().getRecipeManager().getRecipes());
            ready(w, 0);
            claim(w.player, 0);
            test.assertTrue(claimed(w.player, 0), "claimed");
            test.assertTrue(count(w.player, Items.APPLE) == 3, "items");
            test.assertTrue(w.player.experienceLevel == 3, "levels");
            test.assertTrue(count(w.player, Items.DIAMOND) == 2, "command");
            test.assertTrue(w.player.getRecipeBook().contains(Version.id("minecraft:oak_planks")), "recipe");
            var board = test.getLevel().getServer().getScoreboard();
            test.assertTrue(board.getOrCreatePlayerScore(w.player, board.getObjective("invented_points")).get() == 4, "score");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void choiceReward(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, CHECKBOX, reward(0, "choice", "'choices:9': {'0:10': " + item("minecraft:apple", 1) + ", '1:10': " + item("minecraft:dye", 2, 4) + "}"));
            ready(w, 0);
            claim(w.player, 0);
            test.assertTrue(!claimed(w.player, 0), "nothing chosen yet");
            send(w.player, "bq_standard:choice_reward", "{'questID:3': 0, 'rewardID:3': 0, 'selection:3': 99}");
            claim(w.player, 0);
            test.assertTrue(!claimed(w.player, 0), "no such choice");
            send(w.player, "bq_standard:choice_reward", "{'questID:3': 0, 'rewardID:3': 0, 'selection:3': 1}");
            claim(w.player, 0);
            test.assertTrue(claimed(w.player, 0) && count(w.player, Items.LAPIS_LAZULI) == 2 && count(w.player, Items.APPLE) == 0, "the chosen one");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void secondClaimPaysNothing(GameTestHelper test)
    {
        with(test, (w) -> {
            // The command asks for the reward again while it is being paid
            add(0, CHECKBOX, APPLES + ", " + reward(1, "command", "'command:8': '/bq_test_claim', 'viaPlayer:1': 1"));
            var dispatcher = test.getLevel().getServer().getCommands().getDispatcher();
            dispatcher.register(net.minecraft.commands.Commands.literal("bq_test_claim").executes((c) -> {
                claim(c.getSource().getPlayerOrException(), 0);
                return 1;
            }));
            ready(w, 0);
            claim(w.player, 0);
            claim(w.player, 0);
            send(w.player, "betterquesting:quest_action", "{'action:3': 0, 'questIDs:11': [0, 0, 0]}");
            pass(200);
            test.assertTrue(count(w.player, Items.APPLE) == 3, "paid once, not " + count(w.player, Items.APPLE));
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void claimSurvivesReload(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, CHECKBOX, APPLES);
            ready(w, 0);
            claim(w.player, 0);
            SaveLoadHandler.INSTANCE.markDirty();
            test.getLevel().getServer().saveEverything(true, true, true); // The save hook writes the book
            QuestDatabase.INSTANCE.reset();
            SaveLoadHandler.INSTANCE.loadDatabases(worldDir(test));
            test.assertTrue(claimed(w.player, 0), "still claimed");
            claim(w.player, 0);
            test.assertTrue(count(w.player, Items.APPLE) == 3, "not paid again");
        });
    }

    // === Quest rules ===

    @GameTest(template = EMPTY_STRUCTURE)
    public void prerequisitesWithAnyOf(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, CHECKBOX, "");
            add(1, CHECKBOX, "");
            IQuest last = add(2, CHECKBOX, "");
            last.setRequirements(new int[]{0, 1});
            last.setProperty(NativeProps.LOGIC_QUEST, EnumLogic.OR);
            check(w.player, 2);
            test.assertTrue(!taskDone(w.player, 2), "locked");
            check(w.player, 1);
            begin();
            pass(60);
            check(w.player, 2);
            begin();
            finishes(w, 2, "one of the two opened it");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void repeatableQuest(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, CHECKBOX, APPLES).setProperty(NativeProps.REPEAT_TIME, 0);
            ready(w, 0);
            claim(w.player, 0);
            pass(300);
            test.assertTrue(!claimed(w.player, 0) && !taskDone(w.player, 0), "reset");
            claim(w.player, 0);
            test.assertTrue(count(w.player, Items.APPLE) == 3, "nothing before it is done again");
            check(w.player, 0);
            pass(60);
            claim(w.player, 0);
            test.assertTrue(count(w.player, Items.APPLE) == 6, "paid again after doing it again");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void partySharing(GameTestHelper test)
    {
        with(test, (w) -> {
            ServerPlayer other = w.join();
            IParty party = PartyManager.INSTANCE.createNew(0);
            party.setStatus(w.player.getUUID(), EnumPartyStatus.OWNER);
            party.setStatus(other.getUUID(), EnumPartyStatus.MEMBER);
            add(0, retrieval(false, "'0:10': " + item("minecraft:stone", 5)), APPLES);
            begin();
            w.player.getInventory().add(new ItemStack(Items.STONE, 2));
            other.getInventory().add(new ItemStack(Items.STONE, 3));
            pass(60);
            test.assertTrue(complete(w.player, 0) && complete(other, 0), "together they hold enough");
            claim(w.player, 0);
            claim(other, 0);
            claim(other, 0);
            test.assertTrue(count(w.player, Items.APPLE) == 3 && count(other, Items.APPLE) == 3, "each is paid once");
        });
    }

    // === Commands and hostile input ===

    @GameTest(template = EMPTY_STRUCTURE)
    public void commands(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, CHECKBOX, APPLES);
            var server = test.getLevel().getServer();
            String id = w.player.getUUID().toString();
            server.getCommands().performPrefixedCommand(w.player.createCommandSourceStack().withSuppressedOutput(), "bq_admin complete 0");
            test.assertTrue(!complete(w.player, 0), "not for a player without permission");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "bq_admin complete 0 " + id);
            test.assertTrue(complete(w.player, 0), "completed by the console");
            claim(w.player, 0);
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "bq_admin reset 0 " + id);
            test.assertTrue(!complete(w.player, 0), "reset");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "bq_admin lives set 4 " + id);
            test.assertTrue(betterquesting.storage.LifeDatabase.INSTANCE.getLives(w.player.getUUID()) == 4, "lives");
            QuestSettings.INSTANCE.setProperty(NativeProps.HARDCORE, true);
            w.player.die(w.player.damageSources().generic());
            test.assertTrue(betterquesting.storage.LifeDatabase.INSTANCE.getLives(w.player.getUUID()) == 3, "a death costs a life");
            QuestSettings.INSTANCE.setProperty(NativeProps.HARDCORE, false);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void badPackets(GameTestHelper test)
    {
        with(test, (w) -> {
            add(0, CHECKBOX, APPLES);
            var player = ServerBridge.get().wrap(w.player);
            Random random = new Random(4);

            for(int i = 0; i < 200; i++)
            {
                byte[] junk = new byte[random.nextInt(200)];
                random.nextBytes(junk);
                if(junk.length > 0 && i % 2 == 0) junk[0] = 10;
                PacketTypeRegistry.INSTANCE.receive(player, junk);
            }

            PacketTypeRegistry.INSTANCE.receive(player, new byte[1_000_000]);
            NBTTagCompound huge = new NBTTagCompound();
            huge.setInteger("size", Integer.MAX_VALUE);
            huge.setByteArray("data", new byte[100]);
            try
            {
                PacketTypeRegistry.INSTANCE.receive(player, PacketAssembly.encode(huge));
            } catch(IOException e)
            {
                throw new IllegalStateException(e);
            }
            test.assertTrue(PacketAssembly.FROM_CLIENTS.openCount() == 0, "nothing is held for them");
            send(w.player, "betterquesting:no_such_message", "{}");
            send(w.player, "betterquesting:quest_action", "{'action:3': 0, 'questIDs:11': [-5, 123456]}");
            send(w.player, "betterquesting:quest_action", "{'action:8': 'claim'}");
            send(w.player, "betterquesting:quest_edit", "{'action:3': 1, 'questIDs:11': [0]}");
            send(w.player, "betterquesting:main_sync", "{}");
            test.assertTrue(QuestDatabase.INSTANCE.getValue(0) != null && !claimed(w.player, 0), "nothing changed");
        });
    }
}

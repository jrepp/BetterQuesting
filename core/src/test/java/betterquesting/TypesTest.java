package betterquesting;

import betterquesting.api.placeholders.rewards.RewardPlaceholder;
import betterquesting.api.placeholders.tasks.TaskPlaceholder;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.questing.rewards.RewardRegistry;
import betterquesting.questing.rewards.RewardStorage;
import betterquesting.questing.tasks.TaskRegistry;
import betterquesting.questing.tasks.TaskStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.TreeSet;
import java.util.stream.Stream;

import static betterquesting.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class TypesTest
{
    private static final String A = "00000000-0000-0000-0000-00000000000a";
    private static final String ITEM = "{'id:8': 'gonemod:widget', 'Count:3': 200, 'Damage:2': 7, 'OreDict:8': '', "
            + "'tag:10': {'n:8': 'x'}, 'ForgeCaps:10': {'c:3': 1}}";
    private static final String USERS = "'completeUsers:9': {'0:8': '" + A + "'}";
    private static final String COUNT = USERS + ", 'userProgress:9': {'0:10': {'uuid:8': '" + A + "', 'value:3': 2}}";
    private static final String COUNTS = USERS + ", 'userProgress:9': {'0:10': {'uuid:8': '" + A + "', 'data:9': {'0:3': 2}}}";

    record Case(String id, String config, String progress)
    {
        @Override
        public String toString()
        {
            return id;
        }
    }

    static Stream<Case> tasks()
    {
        return Stream.of(
                new Case("retrieval", "'partialMatch:1': 1, 'ignoreNBT:1': 0, 'consume:1': 1, 'groupDetect:1': 0, 'autoConsume:1': 0, 'requiredItems:9': {'0:10': " + ITEM + "}", COUNTS),
                new Case("crafting", "'partialMatch:1': 1, 'ignoreNBT:1': 0, 'allowCraft:1': 1, 'allowSmelt:1': 0, 'allowAnvil:1': 1, 'requiredItems:9': {'0:10': " + ITEM + "}", COUNTS),
                new Case("hunt", "'target:8': 'gonemod:beast', 'required:3': 5, 'subtypes:1': 1, 'ignoreNBT:1': 1, 'targetNBT:10': {'a:1': 1}, 'damageType:8': ''", COUNT),
                new Case("block_break", "'blocks:9': {'0:10': {'blockID:8': 'GoneMod:Ore', 'meta:3': -1, 'nbt:10': {}, 'amount:3': 4, 'oreDict:8': ''}}", COUNTS),
                new Case("location", "'name:8': 'Here', 'posX:3': 1, 'posY:3': 2, 'posZ:3': 3, 'dimension:3': -1, 'biome:8': '', 'structure:8': '', 'range:3': 10, 'visible:1': 0, 'hideInfo:1': 0, 'invert:1': 0, 'taxiCabDist:1': 1", USERS),
                new Case("fluid", "'ignoreNBT:1': 0, 'consume:1': 1, 'groupDetect:1': 0, 'autoConsume:1': 0, 'requiredFluids:9': {'0:10': {'FluidName:8': 'gonemod_goo', 'Amount:3': 1000, 'Tag:10': {'p:3': 1}}}", COUNTS),
                new Case("checkbox", "", USERS),
                new Case("meeting", "'target:8': 'gonemod:trader', 'range:3': 4, 'amount:3': 1, 'subtypes:1': 1, 'ignoreNBT:1': 1, 'targetNBT:10': {}", USERS),
                new Case("advancement", "'advancement_id:8': 'gonemod:story/start'", USERS),
                new Case("tame", "'target:8': 'gonemod:pet', 'required:3': 1, 'subtypes:1': 1, 'ignoreNBT:1': 1, 'targetNBT:10': {}", COUNT),
                new Case("xp", "'amount:3': 30, 'isLevels:1': 1, 'consume:1': 0", USERS + ", 'userProgress:9': {'0:10': {'uuid:8': '" + A + "', 'value:4': 12}}"),
                new Case("interact_item", "'item:10': " + ITEM + ", 'block:10': {'blockID:8': 'minecraft:air', 'meta:3': -1, 'nbt:10': {}, 'amount:3': 1, 'oreDict:8': ''}, 'ignoreNbt:1': 0, 'partialMatch:1': 1, 'allowMainHand:1': 1, 'allowOffHand:1': 0, 'requiredUses:3': 2, 'onInteract:1': 1, 'onHit:1': 0", COUNT),
                new Case("interact_entity", "'item:10': " + ITEM + ", 'ignoreItemNBT:1': 0, 'partialItemMatch:1': 1, 'targetID:8': 'gonemod:npc', 'targetNBT:10': {}, 'ignoreTargetNBT:1': 1, 'targetSubtypes:1': 1, 'allowMainHand:1': 1, 'allowOffHand:1': 1, 'requiredUses:3': 1, 'onInteract:1': 1, 'onHit:1': 0", COUNT),
                new Case("scoreboard", "'scoreName:8': 'Kills', 'scoreDisp:8': 'Kills', 'type:8': 'dummy', 'target:3': 3, 'unitConversion:5': 0.5, 'unitSuffix:8': 'k', 'operation:8': 'LESS_THAN'", USERS),
                new Case("trigger", "'description:8': 'd', 'trigger:8': 'minecraft:tick', 'conditions:8': '{}'", USERS));
    }

    static Stream<Case> rewards()
    {
        return Stream.of(
                new Case("item", "'rewards:9': {'0:10': " + ITEM + "}", null),
                new Case("choice", "'choices:9': {'0:10': " + ITEM + ", '1:10': " + ITEM + "}", null),
                new Case("xp", "'amount:3': 5, 'isLevels:1': 0", null),
                new Case("command", "'command:8': '/say hi', 'title:8': 't', 'description:8': 'd', 'viaPlayer:1': 1, 'hideBlockIcon:1': 0, 'asScript:1': 0", null),
                new Case("scoreboard", "'score:8': 'Rep', 'type:8': 'dummy', 'value:3': -2, 'relative:1': 0", null),
                new Case("recipe", "'recipes:8': 'gonemod:a\\\\ngonemod:b'", null));
    }

    private static TreeSet<String> sorted(Stream<String> ids)
    {
        return new TreeSet<>(ids.toList());
    }

    private static String entry(String idKey, String id, String body)
    {
        return "{'" + idKey + ":8': '" + id + "', 'index:3': 2" + (body.isEmpty() ? "" : ", " + body) + "}";
    }

    @BeforeEach
    void setUp()
    {
        Fixtures.setUp();
        captureLogs();
    }

    @Test
    void everyRegisteredTypeHasACase()
    {
        assertEquals(sorted(TaskRegistry.INSTANCE.getAll().stream().map(f -> f.getRegistryName().getPath())), sorted(tasks().map(Case::id)));
        assertEquals(sorted(RewardRegistry.INSTANCE.getAll().stream().map(f -> f.getRegistryName().getPath())), sorted(rewards().map(Case::id)));
    }

    @ParameterizedTest
    @MethodSource("tasks")
    void taskRoundTrips(Case c)
    {
        String config = "{'l:9': {'0:10': " + entry("taskID", "bq_standard:" + c.id(), c.config()) + "}}";
        String progress = "{'l:9': {'0:10': " + entry("taskID", "bq_standard:" + c.id(), c.progress()) + "}}";

        TaskStorage storage = new TaskStorage();
        storage.readFromNBT(nbt(config).getTagList("l", 10), false);
        storage.readProgressFromNBT(nbt(progress).getTagList("l", 10), false);

        ITask task = storage.getValue(2);
        assertFalse(task instanceof TaskPlaceholder);
        assertTrue(task.isComplete(ALICE));

        NBTTagCompound out = new NBTTagCompound();
        out.setTag("l", storage.writeToNBT(new NBTTagList(), null));
        assertEquals(List.of(), JsonDiff.diff(json(config), toJson(out)));

        out.setTag("l", storage.writeProgressToNBT(new NBTTagList(), null));
        assertEquals(List.of(), JsonDiff.diff(json(progress), toJson(out)));

        task.resetUser(ALICE);
        assertFalse(task.isComplete(ALICE));
    }

    @ParameterizedTest
    @MethodSource("rewards")
    void rewardRoundTrips(Case c)
    {
        String config = "{'l:9': {'0:10': " + entry("rewardID", "bq_standard:" + c.id(), c.config()) + "}}";

        RewardStorage storage = new RewardStorage();
        storage.readFromNBT(nbt(config).getTagList("l", 10), false);
        assertFalse(storage.getValue(2) instanceof RewardPlaceholder);

        NBTTagCompound out = new NBTTagCompound();
        out.setTag("l", storage.writeToNBT(new NBTTagList(), null));
        assertEquals(List.of(), JsonDiff.diff(json(config), toJson(out)));
    }

    @Test
    void unknownTaskBecomesPlaceholderAndKeepsItsData()
    {
        String orig = "{'taskID:8': 'gonemod:dance', 'index:3': 0, 'steps:3': 4}";
        String config = "{'l:9': {'0:10': " + orig + "}}";
        String progress = "{'l:9': {'0:10': {'taskID:8': 'gonemod:dance', 'index:3': 0, 'done:1': 1}}}";

        TaskStorage storage = new TaskStorage();
        storage.readFromNBT(nbt(config).getTagList("l", 10), false);
        storage.readProgressFromNBT(nbt(progress).getTagList("l", 10), false);
        assertInstanceOf(TaskPlaceholder.class, storage.getValue(0));

        NBTTagCompound out = new NBTTagCompound();
        out.setTag("l", storage.writeToNBT(new NBTTagList(), null));
        // As in the original, the saved form wraps the unknown data
        assertEquals(List.of(), JsonDiff.diff(
                json("{'l:9': {'0:10': {'taskID:8': 'betterquesting:placeholder', 'index:3': 0, 'orig_data:10': " + orig + "}}}"),
                toJson(out)));

        // and the wrapped form loads and saves unchanged
        TaskStorage again = new TaskStorage();
        again.readFromNBT(out.getTagList("l", 10), false);
        NBTTagCompound second = new NBTTagCompound();
        second.setTag("l", again.writeToNBT(new NBTTagList(), null));
        assertEquals(List.of(), JsonDiff.diff(toJson(out), toJson(second)));

        out.setTag("l", storage.writeProgressToNBT(new NBTTagList(), null));
        assertEquals("gonemod:dance", out.getTagList("l", 10).getCompoundTagAt(0).getCompoundTag("orig_prog").getString("taskID"));
    }

    @Test
    void unknownRewardBecomesPlaceholderAndKeepsItsData()
    {
        String orig = "{'rewardID:8': 'gonemod:cake', 'index:3': 0, 'slices:3': 4}";
        RewardStorage storage = new RewardStorage();
        storage.readFromNBT(nbt("{'l:9': {'0:10': " + orig + "}}").getTagList("l", 10), false);
        assertInstanceOf(RewardPlaceholder.class, storage.getValue(0));

        NBTTagCompound out = new NBTTagCompound();
        out.setTag("l", storage.writeToNBT(new NBTTagList(), null));
        assertEquals(List.of(), JsonDiff.diff(
                json("{'l:9': {'0:10': {'rewardID:8': 'betterquesting:placeholder', 'index:3': 0, 'orig_data:10': " + orig + "}}}"),
                toJson(out)));
    }
}

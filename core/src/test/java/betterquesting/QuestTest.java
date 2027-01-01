package betterquesting;

import betterquesting.api.enums.EnumLogic;
import betterquesting.api.enums.EnumPartyStatus;
import betterquesting.api.enums.EnumQuestState;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.party.IParty;
import betterquesting.api.utils.BigItemStack;
import betterquesting.compat.mc.Items;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.QuestLineDatabase;
import betterquesting.questing.party.PartyManager;
import betterquesting.storage.PropertyContainer;
import betterquesting.storage.QuestSettings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static betterquesting.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class QuestTest
{
    @BeforeEach
    void setUp()
    {
        Fixtures.setUp();
        captureLogs();
    }

    @ParameterizedTest
    @CsvSource({
            "AND,2,2,true", "AND,1,2,false", "NAND,1,2,true", "NAND,2,2,false", "OR,1,2,true", "OR,0,2,false",
            "NOR,0,2,true", "NOR,1,2,false", "XOR,1,2,true", "XOR,2,2,false", "XNOR,1,2,true", "XNOR,2,2,false"})
    void logic(EnumLogic logic, int inputs, int total, boolean expected)
    {
        assertEquals(expected, logic.getResult(inputs, total));
    }

    @Test
    void stateFollowsRequirementsCompletionAndClaim()
    {
        IQuest first = QuestDatabase.INSTANCE.createNew(0);
        IQuest second = QuestDatabase.INSTANCE.createNew(1);
        second.setRequirements(new int[]{0});
        second.getRewards().add(0, betterquesting.questing.rewards.RewardRegistry.INSTANCE.createNew(new betterquesting.compat.mc.ResourceLocation("bq_standard:xp")));

        assertEquals(EnumQuestState.LOCKED, second.getState(ALICE));
        first.setComplete(ALICE, 5);
        assertEquals(EnumQuestState.UNLOCKED, second.getState(ALICE));
        assertEquals(EnumQuestState.COMPLETED, first.getState(ALICE), "nothing to claim");
        second.setComplete(ALICE, 6);
        assertEquals(EnumQuestState.UNCLAIMED, second.getState(ALICE));
        assertFalse(second.isComplete(BOB));
        second.setClaimed(ALICE, 7);
        assertEquals(EnumQuestState.COMPLETED, second.getState(ALICE));
        assertEquals(7, second.getCompletionInfo(ALICE).getLong("timestamp"));

        second.resetUser(ALICE, false);
        assertFalse(second.hasClaimed(ALICE));
        assertTrue(second.isComplete(ALICE));
        second.resetUser(ALICE, true);
        assertFalse(second.isComplete(ALICE));

        second.setProperty(NativeProps.GLOBAL, true);
        second.setClaimed(BOB, 8);
        assertTrue(second.isComplete(ALICE));
        assertTrue(second.hasClaimed(ALICE), "a global reward that is not shared is claimed once");
        second.setProperty(NativeProps.GLOBAL_SHARE, true);
        assertFalse(second.hasClaimed(ALICE));
    }

    @Test
    void propertiesHaveDefaultsAndKeepUnknownOnes()
    {
        PropertyContainer props = new PropertyContainer();
        assertEquals(-1, props.getProperty(NativeProps.REPEAT_TIME));
        assertFalse(props.hasProperty(NativeProps.REPEAT_TIME));

        props.readFromNBT(nbt("{'betterquesting:10': {'repeattime:3': 20, 'repeatTime:3': 5, 'later:8': 'x'}, 'addon:10': {'k:1': 1}}"));
        assertEquals(20, props.getProperty(NativeProps.REPEAT_TIME));
        assertEquals(List.of(), JsonDiff.diff(
                json("{'betterquesting:10': {'repeattime:3': 20, 'repeatTime:3': 5, 'later:8': 'x'}, 'addon:10': {'k:1': 1}}"),
                toJson(props.writeToNBT(new NBTTagCompound()))));

        props.setProperty(NativeProps.ICON, new BigItemStack(Items.BOOK, 3));
        assertEquals(3, props.getProperty(NativeProps.ICON).stackSize);
        props.removeProperty(NativeProps.REPEAT_TIME);
        assertFalse(props.hasProperty(NativeProps.REPEAT_TIME));

        QuestSettings.INSTANCE.reset();
        assertEquals(3, QuestSettings.INSTANCE.getProperty(NativeProps.LIVES_DEF));
    }

    @Test
    void oldItemFormsAreReadAsTheOriginalDoes()
    {
        BigItemStack stack = new BigItemStack(nbt("{'id:2': 276, 'Count:3': 1000, 'Damage:2': -1}"));
        assertEquals(List.of(), JsonDiff.diff(
                json("{'id:2': 276, 'Count:3': 1000, 'Damage:2': 32767, 'OreDict:8': ''}"),
                toJson(stack.writeToNBT(new NBTTagCompound()))));
    }

    @Test
    void oldPrerequisiteListsAreRead()
    {
        IQuest quest = QuestDatabase.INSTANCE.createNew(0);
        quest.readFromNBT(nbt("{'preRequisites:9': {'0:4': 3, '1:4': 9}}"));
        assertArrayEquals(new int[]{3, 9}, quest.getRequirements());
    }

    @Test
    void questLinesKeepTheirOrder()
    {
        String lines = "{'l:9': {'0:10': {'lineID:3': 0, 'order:3': 1}, '1:10': {'lineID:3': 4, 'order:3': 0, "
                + "'quests:9': {'0:10': {'id:3': 2, 'size:3': 32, 'x:3': -24, 'y:3': 8}}}}}";
        QuestLineDatabase.INSTANCE.readFromNBT(nbt(lines).getTagList("l", 10), false);

        assertEquals(4, QuestLineDatabase.INSTANCE.getSortedEntries().get(0).getID());
        NBTTagList out = QuestLineDatabase.INSTANCE.writeToNBT(new NBTTagList(), null);
        assertEquals(1, out.getCompoundTagAt(0).getInteger("order"));
        assertEquals(32, out.getCompoundTagAt(1).getTagList("quests", 10).getCompoundTagAt(0).getInteger("sizeY"));
    }

    @Test
    void parties()
    {
        String party = "{'l:9': {'0:10': {'partyID:3': 3, 'members:9': {"
                + "'0:10': {'uuid:8': '" + ALICE + "', 'status:8': 'OWNER'}, "
                + "'1:10': {'uuid:8': '" + BOB + "', 'status:8': 'MEMBER'}}, "
                + "'properties:10': {'betterquesting:10': {'name:8': 'Two'}}}}}";
        PartyManager.INSTANCE.readFromNBT(nbt(party).getTagList("l", 10), false);

        NBTTagCompound out = new NBTTagCompound();
        out.setTag("l", PartyManager.INSTANCE.writeToNBT(new NBTTagList(), null));
        assertEquals(List.of(), JsonDiff.diff(json(party), toJson(out)));

        IParty loaded = PartyManager.INSTANCE.getValue(3);
        assertEquals(3, PartyManager.INSTANCE.getParty(BOB).getID());
        loaded.kickUser(ALICE);
        assertEquals(EnumPartyStatus.OWNER, loaded.getStatus(BOB));
    }
}

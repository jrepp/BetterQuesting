package betterquesting.gui;

import betterquesting.api.enums.EnumPartyStatus;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.IQuestLine;
import betterquesting.api.questing.IQuestLineEntry;
import betterquesting.api.questing.party.IParty;
import betterquesting.api.questing.rewards.IReward;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.api.utils.BigItemStack;
import betterquesting.compat.gui.QuestClient;
import betterquesting.compat.mc.Item;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.handlers.SaveLoadHandler;
import betterquesting.network.PacketAssembly;
import betterquesting.network.PacketSender;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.QuestLineDatabase;
import betterquesting.questing.QuestLineEntry;
import betterquesting.questing.party.PartyManager;
import betterquesting.questing.rewards.RewardRegistry;
import betterquesting.questing.tasks.TaskRegistry;
import betterquesting.storage.NameCache;
import bq_standard.core.proxies.CommonProxy;
import bq_standard.rewards.RewardChoice;
import bq_standard.rewards.RewardItem;
import bq_standard.rewards.RewardXP;
import bq_standard.tasks.TaskRetrieval;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** An invented quest book and a client that writes down what it is asked. */
final class QuestBook implements QuestClient
{
    static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    static final UUID FRIEND = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final CommonProxy EXPANSION = new CommonProxy();

    final List<String> requests = new ArrayList<>();

    static QuestBook create()
    {
        EXPANSION.registerExpansion();
        SaveLoadHandler.INSTANCE.unloadDatabases();

        IQuest sapling = quest(0, "Plant a Sapling", "Every orchard starts with one tree. Find a quiet spot, dig a hole and look after it.", "sapling");
        add(sapling, task("checkbox"));
        add(sapling, item("bread", 4));

        IQuest apples = quest(1, "Gather Apples", "The first fruit is ripe.\n\nBring a basket of apples to the cellar. Choose what you would like in return.", "apple", 0);
        TaskRetrieval retrieval = (TaskRetrieval)task("retrieval");
        retrieval.requiredItems.add(stack("apple", 16));
        retrieval.requiredItems.add(stack("wicker_basket", 1));
        add(apples, retrieval);
        RewardChoice choice = (RewardChoice)reward("choice");
        choice.choices.add(stack("pruning_shears", 1));
        choice.choices.add(stack("ladder", 2));
        choice.choices.add(stack("honey_cake", 3));
        choice.setSelection(PLAYER, 1);
        add(apples, choice);
        RewardXP xp = (RewardXP)reward("xp");
        xp.amount = 5;
        xp.levels = true;
        add(apples, xp);

        IQuest cider = quest(2, "Press Cider", "A press, a barrel and a little patience.", "barrel", 1);
        add(cider, task("checkbox"));
        add(cider, item("cider_bottle", 3));

        IQuest hives = quest(3, "Tend the Hives", "The bees want flowers near their boxes.", "honeycomb", 0);
        add(hives, task("checkbox"));

        IQuest festival = quest(4, "Harvest Festival", "Invite the whole valley.", "lantern", 2, 3);
        festival.setProperty(NativeProps.MAIN, true);
        add(festival, task("checkbox"));

        quest(5, "Light the Lamp", "The tower has been dark for a long time.", "torch");

        IQuestLine orchard = line(0, "The Orchard", "Grow an orchard from a single sapling, and share what it gives.", "oak_leaves");
        place(orchard, 0, 0, 48, 24);
        place(orchard, 1, 64, 16, 24);
        place(orchard, 2, 128, 16, 24);
        place(orchard, 3, 64, 80, 24);
        place(orchard, 4, 192, 44, 32);
        IQuestLine lighthouse = line(1, "The Lighthouse", "Bring the light back to the coast.", "sea_lantern");
        place(lighthouse, 5, 0, 0, 24);

        sapling.setComplete(PLAYER, 1000);
        sapling.setClaimed(PLAYER, 2000);
        apples.setComplete(PLAYER, 3000);
        apples.getTasks().getEntries().forEach(t -> t.getValue().setComplete(PLAYER));

        NBTTagList names = new NBTTagList();
        names.appendTag(name(PLAYER, "Robin"));
        names.appendTag(name(FRIEND, "Wren"));
        NameCache.INSTANCE.readFromNBT(names, false);
        return new QuestBook();
    }

    static IParty party()
    {
        IParty party = PartyManager.INSTANCE.createNew(0);
        party.getProperties().setProperty(NativeProps.NAME, "Cider Makers");
        party.setStatus(PLAYER, EnumPartyStatus.OWNER);
        party.setStatus(FRIEND, EnumPartyStatus.MEMBER);
        return party;
    }

    private static NBTTagCompound name(UUID id, String name)
    {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("uuid", id.toString());
        tag.setString("name", name);
        return tag;
    }

    static BigItemStack stack(String id, int count)
    {
        return new BigItemStack(new Item("minecraft:" + id), count);
    }

    private static IQuest quest(int id, String name, String description, String icon, int... requirements)
    {
        IQuest quest = QuestDatabase.INSTANCE.createNew(id);
        quest.setProperty(NativeProps.NAME, name);
        quest.setProperty(NativeProps.DESC, description);
        quest.setProperty(NativeProps.ICON, stack(icon, 1));
        quest.setRequirements(requirements);
        return quest;
    }

    private static IQuestLine line(int id, String name, String description, String icon)
    {
        IQuestLine line = QuestLineDatabase.INSTANCE.createNew(id);
        line.setProperty(NativeProps.NAME, name);
        line.setProperty(NativeProps.DESC, description);
        line.setProperty(NativeProps.ICON, stack(icon, 1));
        return line;
    }

    private static void place(IQuestLine line, int quest, int x, int y, int size)
    {
        IQuestLineEntry entry = new QuestLineEntry(x, y, size, size);
        line.add(quest, entry);
    }

    private static ITask task(String type)
    {
        return TaskRegistry.INSTANCE.createNew(new ResourceLocation("bq_standard:" + type));
    }

    private static IReward reward(String type)
    {
        return RewardRegistry.INSTANCE.createNew(new ResourceLocation("bq_standard:" + type));
    }

    private static IReward item(String id, int count)
    {
        RewardItem reward = (RewardItem)reward("item");
        reward.items.add(stack(id, count));
        return reward;
    }

    private static void add(IQuest quest, ITask task)
    {
        quest.getTasks().add(quest.getTasks().nextID(), task);
    }

    private static void add(IQuest quest, IReward reward)
    {
        quest.getRewards().add(quest.getRewards().nextID(), reward);
    }

    @Override public UUID playerId() { return PLAYER; }
    @Override public String playerName() { return "Robin"; }
    @Override public List<String> onlinePlayers() { return Arrays.asList("Robin", "Wren", "Finch"); }
    /** Notes what the screens send to the server. */
    void record()
    {
        PacketAssembly server = new PacketAssembly(1 << 20, 1 << 24);
        PacketSender.INSTANCE.setClientTransport((frame) -> {
            try
            {
                note(server.assemblePacket(PLAYER, PacketAssembly.decode(frame)));
            } catch(IOException e)
            {
                throw new UncheckedIOException(e);
            }
        });
    }

    private void note(NBTTagCompound message)
    {
        switch(message.getString("ID"))
        {
            case "betterquesting:quest_action":
                requests.add((message.getInteger("action") == 0 ? "claim " : "detect ") + Arrays.toString(message.getIntArray("questIDs")));
                break;
            case "betterquesting:party_action":
                requests.add("party " + message.getInteger("action"));
                break;
            default:
                if(message.hasKey("rewardID")) requests.add("choice " + message.getInteger("questID") + " " + message.getInteger("rewardID") + " " + message.getInteger("selection"));
                else requests.add("click " + message.getInteger("questID") + " " + message.getInteger("taskID"));
        }
    }
}

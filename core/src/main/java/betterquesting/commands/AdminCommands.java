package betterquesting.commands;

import betterquesting.api.api.QuestingAPI;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.IQuestLine;
import betterquesting.api.questing.IQuestLineEntry;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.api.storage.BQ_Settings;
import betterquesting.api.utils.JsonHelper;
import betterquesting.api.utils.NBTConverter;
import betterquesting.api2.storage.DBEntry;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.MinecraftServer;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.core.BetterQuesting;
import betterquesting.handlers.SaveLoadHandler;
import betterquesting.network.handlers.*;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.QuestLineDatabase;
import betterquesting.storage.LifeDatabase;
import betterquesting.storage.NameCache;
import betterquesting.storage.QuestSettings;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.regex.Pattern;

/** What the /bq_admin and /bq_user commands do. Replies are the original translation keys. */
public class AdminCommands
{
    public interface Reply
    {
        void send(String key, Object... args);
    }

    private static final Pattern FILE_NAME = Pattern.compile("[A-Za-z0-9_\\- ]{1,64}");

    /** An online player's name, a UUID, or a name seen before. Null if unknown. */
    public static UUID findPlayerID(String name)
    {
        MinecraftServer server = MinecraftServer.getInstance();
        EntityPlayer player = server == null ? null : server.getPlayerByUsername(name);
        if(player != null) return QuestingAPI.getQuestingUUID(player);

        try
        {
            return UUID.fromString(name);
        } catch(IllegalArgumentException e)
        {
            return NameCache.INSTANCE.getUUID(name);
        }
    }

    private static EntityPlayer online(UUID uuid)
    {
        MinecraftServer server = MinecraftServer.getInstance();
        return server == null || uuid == null ? null : server.getPlayerByUUID(uuid);
    }

    /** @param value null to toggle */
    public static void edit(Reply reply, Boolean value)
    {
        toggle(reply, value, "betterquesting.cmd.edit", NativeProps.EDIT_MODE);
    }

    public static void hardcore(Reply reply, Boolean value)
    {
        toggle(reply, value, "betterquesting.cmd.hardcore", NativeProps.HARDCORE);
    }

    private static void toggle(Reply reply, Boolean value, String key, betterquesting.api.properties.IPropertyType<Boolean> prop)
    {
        boolean flag = value != null ? value : !QuestSettings.INSTANCE.getProperty(prop);
        QuestSettings.INSTANCE.setProperty(prop, flag);
        reply.send(key, flag ? "on" : "off");
        SaveLoadHandler.INSTANCE.markDirty();
        NetSettingSync.sendSync(null);
    }

    /** @return false if there is no such quest */
    public static boolean complete(Reply reply, int id, UUID uuid)
    {
        IQuest quest = QuestDatabase.INSTANCE.getValue(id);
        if(quest == null) return false;

        setQuestStates(new int[]{id}, true, uuid);
        reply.send("betterquesting.cmd.complete", quest.getProperty(NativeProps.NAME), NameCache.INSTANCE.getName(uuid));
        return true;
    }

    public static void setQuestStates(int[] questIDs, boolean state, UUID targetID)
    {
        List<DBEntry<IQuest>> questList = QuestDatabase.INSTANCE.bulkLookup(questIDs);

        for(DBEntry<IQuest> entry : questList)
        {
            if(!state)
            {
                entry.getValue().resetUser(targetID, true);
                continue;
            }

            if(entry.getValue().isComplete(targetID))
            {
                entry.getValue().setClaimed(targetID, 0);
            } else
            {
                entry.getValue().setComplete(targetID, 0);

                int done = 0;

                if(!entry.getValue().getProperty(NativeProps.LOGIC_TASK).getResult(done, entry.getValue().getTasks().size())) // Preliminary check
                {
                    for(DBEntry<ITask> task : entry.getValue().getTasks().getEntries())
                    {
                        task.getValue().setComplete(targetID);
                        done++;

                        if(entry.getValue().getProperty(NativeProps.LOGIC_TASK).getResult(done, entry.getValue().getTasks().size()))
                        {
                            break; // Only complete enough quests to claim the reward
                        }
                    }
                }
            }
        }

        SaveLoadHandler.INSTANCE.markDirty();

        EntityPlayer player = online(targetID);
        if(player == null) return;

        questList.forEach((entry) -> player.questCache.markQuestDirty(entry.getID()));
        player.questCache.updateCache(player);
        NetQuestSync.sendSync(player, questIDs, false, true);
    }

    /**
     * @param id null for all quests
     * @param uuid null for all players
     * @return false if there is no such quest
     */
    public static boolean reset(Reply reply, Integer id, UUID uuid)
    {
        String pName = uuid == null ? "NULL" : NameCache.INSTANCE.getName(uuid);
        EntityPlayer player = online(uuid);

        if(id == null)
        {
            for(DBEntry<IQuest> entry : QuestDatabase.INSTANCE.getEntries())
            {
                entry.getValue().resetUser(uuid, true); // Clear progress and state
            }

            if(uuid != null)
            {
                reply.send("betterquesting.cmd.reset.player_all", pName);
                if(player != null) NetQuestSync.sendSync(player, null, false, true);
            } else
            {
                reply.send("betterquesting.cmd.reset.all_all");
                NetQuestSync.quickSync(-1, false, true);
            }
        } else
        {
            IQuest quest = QuestDatabase.INSTANCE.getValue(id);
            if(quest == null) return false;
            quest.resetUser(uuid, true); // Clear progress and state

            if(uuid != null)
            {
                reply.send("betterquesting.cmd.reset.player_single", quest.getProperty(NativeProps.NAME), pName);
                if(player != null) NetQuestSync.sendSync(player, new int[]{id}, false, true);
            } else
            {
                reply.send("betterquesting.cmd.reset.all_single", quest.getProperty(NativeProps.NAME));
                NetQuestSync.quickSync(id, false, true);
            }
        }

        return true;
    }

    /** @return false if there is no such quest */
    public static boolean delete(Reply reply, Integer id)
    {
        if(id == null)
        {
            QuestDatabase.INSTANCE.reset();
            QuestLineDatabase.INSTANCE.reset();
            NetQuestSync.sendSync(null, null, true, true);
            NetChapterSync.sendSync(null, null);
            SaveLoadHandler.INSTANCE.markDirty();
            reply.send("betterquesting.cmd.delete.all");
        } else
        {
            IQuest quest = QuestDatabase.INSTANCE.getValue(id);
            if(quest == null) return false;
            String name = quest.getProperty(NativeProps.NAME);
            deleteQuests(new int[]{id});
            reply.send("betterquesting.cmd.delete.single", name);
        }

        return true;
    }

    public static void deleteQuests(int[] questIDs)
    {
        for(int id : questIDs)
        {
            QuestDatabase.INSTANCE.removeID(id);
            QuestLineDatabase.INSTANCE.removeQuest(id);
        }

        SaveLoadHandler.INSTANCE.markDirty();
        NetQuestSync.sendSync(null, null, true, false);
        NetChapterSync.sendSync(null, null);
    }

    public static void purgeHiddenQuests(Reply reply)
    {
        TreeSet<Integer> knownKeys = new TreeSet<>();

        for(DBEntry<IQuestLine> entry : QuestLineDatabase.INSTANCE.getEntries())
        {
            for(DBEntry<IQuestLineEntry> qle : entry.getValue().getEntries())
            {
                knownKeys.add(qle.getID());
            }
        }

        int[] bulkIDs = QuestDatabase.INSTANCE.getEntries().stream().mapToInt(DBEntry::getID).filter((id) -> !knownKeys.contains(id)).toArray();
        deleteQuests(bulkIDs);
        reply.send("betterquesting.cmd.purge_hidden", bulkIDs.length);
    }

    private static boolean isDefault(String name)
    {
        return name == null || name.equalsIgnoreCase("DefaultQuests");
    }

    // The original used the name as it came, which could point anywhere on the disk
    private static File questFile(String name)
    {
        if(isDefault(name)) return new File(BQ_Settings.defaultDir, "DefaultQuests.json");
        if(!FILE_NAME.matcher(name).matches()) return null;
        return new File(BQ_Settings.defaultDir, "saved_quests/" + name + ".json");
    }

    public static boolean defaultSave(Reply reply, String name)
    {
        File qFile = questFile(name);
        if(qFile == null) return false;

        NBTTagCompound base = new NBTTagCompound();
        base.setTag("questSettings", QuestSettings.INSTANCE.writeToNBT(new NBTTagCompound()));
        base.setTag("questDatabase", QuestDatabase.INSTANCE.writeToNBT(new NBTTagList(), null));
        base.setTag("questLines", QuestLineDatabase.INSTANCE.writeToNBT(new NBTTagList(), null));
        base.setString("format", BetterQuesting.FORMAT);
        JsonHelper.WriteToFile(qFile, NBTConverter.NBTtoJSON_Compound(base, new JsonObject(), true));

        if(isDefault(name)) reply.send("betterquesting.cmd.default.save");
        else reply.send("betterquesting.cmd.default.save2", name + ".json");
        return true;
    }

    public static boolean defaultLoad(Reply reply, String name)
    {
        File qFile = questFile(name);

        if(qFile == null || !qFile.exists())
        {
            reply.send("betterquesting.cmd.default.none");
            return false;
        }

        // Throws on an unreadable file, before anything is changed
        JsonObject j1 = JsonHelper.ReadFromFile(qFile);
        NBTTagCompound nbt1 = NBTConverter.JSONtoNBT_Object(j1, new NBTTagCompound(), true);

        if(!nbt1.hasKey("format", 8) || !nbt1.hasKey("questDatabase", 9)) // The loader for older formats is not ported
        {
            reply.send("betterquesting.cmd.default.none");
            return false;
        }

        boolean editMode = QuestSettings.INSTANCE.getProperty(NativeProps.EDIT_MODE);
        boolean hardMode = QuestSettings.INSTANCE.getProperty(NativeProps.HARDCORE);

        NBTTagList jsonP = QuestDatabase.INSTANCE.writeProgressToNBT(new NBTTagList(), null);

        QuestSettings.INSTANCE.readFromNBT(nbt1.getCompoundTag("questSettings"));
        QuestDatabase.INSTANCE.readFromNBT(nbt1.getTagList("questDatabase", 10), false);
        QuestLineDatabase.INSTANCE.readFromNBT(nbt1.getTagList("questLines", 10), false);

        QuestDatabase.INSTANCE.readProgressFromNBT(jsonP, false);
        QuestSettings.INSTANCE.setProperty(NativeProps.EDIT_MODE, editMode);
        QuestSettings.INSTANCE.setProperty(NativeProps.HARDCORE, hardMode);

        if(isDefault(name)) reply.send("betterquesting.cmd.default.load");
        else reply.send("betterquesting.cmd.default.load2", name + ".json");

        NetSettingSync.sendSync(null);
        NetItemTable.sendSync(null);
        NetQuestSync.quickSync(-1, true, true);
        NetChapterSync.sendSync(null, null);
        SaveLoadHandler.INSTANCE.markDirty();
        return true;
    }

    public static boolean defaultSet(Reply reply, String name)
    {
        File qFile = questFile(name);

        if(qFile == null || isDefault(name) || !qFile.exists())
        {
            reply.send("betterquesting.cmd.default.none");
            return false;
        }

        try
        {
            Files.copy(qFile.toPath(), questFile(null).toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch(IOException e)
        {
            BetterQuesting.logger.error("Unable to set the default quests", e);
            return false;
        }

        reply.send("betterquesting.cmd.default.set", name);
        return true;
    }

    /**
     * @param action add, set, max or default
     * @param playerID null for everyone online
     */
    public static boolean lives(Reply reply, String action, int value, UUID playerID)
    {
        String pName = playerID == null? "NULL" : NameCache.INSTANCE.getName(playerID);
        MinecraftServer server = MinecraftServer.getInstance();
        List<UUID> targets = new ArrayList<>();
        if(playerID != null) targets.add(playerID);
        else if(server != null) server.getPlayers().forEach((p) -> targets.add(QuestingAPI.getQuestingUUID(p)));

        if(action.equalsIgnoreCase("set"))
        {
            int lives = Math.max(1, value);

            for(UUID uuid : targets)
            {
                LifeDatabase.INSTANCE.setLives(uuid, lives);
                sendLives(uuid);
            }

            if(playerID != null) reply.send("betterquesting.cmd.lives.set_player", pName, lives);
            else reply.send("betterquesting.cmd.lives.set_all", lives);
        } else if(action.equalsIgnoreCase("add"))
        {
            for(UUID uuid : targets)
            {
                LifeDatabase.INSTANCE.setLives(uuid, LifeDatabase.INSTANCE.getLives(uuid) + value);
                sendLives(uuid);
            }

            String verb = value >= 0 ? "add" : "remove";
            if(playerID != null) reply.send("betterquesting.cmd.lives." + verb + "_player", Math.abs(value), pName, LifeDatabase.INSTANCE.getLives(playerID));
            else reply.send("betterquesting.cmd.lives." + verb + "_all", Math.abs(value));
        } else if(action.equalsIgnoreCase("max"))
        {
            QuestSettings.INSTANCE.setProperty(NativeProps.LIVES_MAX, Math.max(1, value));
            reply.send("betterquesting.cmd.lives.max", Math.max(1, value));
        } else if(action.equalsIgnoreCase("default"))
        {
            QuestSettings.INSTANCE.setProperty(NativeProps.LIVES_DEF, Math.max(1, value));
            reply.send("betterquesting.cmd.lives.default", Math.max(1, value));
        } else
        {
            return false;
        }

        SaveLoadHandler.INSTANCE.markDirty();
        return true;
    }

    private static void sendLives(UUID uuid)
    {
        EntityPlayer target = online(uuid);
        if(target != null) NetLifeSync.sendSync(new EntityPlayer[]{target}, new UUID[]{uuid});
    }

    public static void refresh(Reply reply, EntityPlayer player)
    {
        NetBulkSync.sendReset(player, true, true);
        reply.send("betterquesting.cmd.refresh");
    }
}

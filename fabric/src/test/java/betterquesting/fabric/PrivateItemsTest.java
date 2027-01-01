package betterquesting.fabric;

import betterquesting.api.questing.IQuest;
import betterquesting.api.storage.BQ_Settings;
import betterquesting.api2.storage.DBEntry;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.log.Logger;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.core.BetterQuesting;
import betterquesting.handlers.SaveLoadHandler;
import betterquesting.network.handlers.NetItemTable;
import betterquesting.questing.QuestDatabase;
import bq_standard.core.proxies.CommonProxy;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * How much of a real quest book has items that exist today. Prints counts only: nothing from the book may reach the
 * output, so messages of the log and of exceptions are not passed on.
 */
@EnabledIfEnvironmentVariable(named = "BQ_PRIVATE_DATA", matches = ".+")
class PrivateItemsTest
{
    @TempDir
    Path dir;

    @Test
    void resolvableItems() throws IOException
    {
        Path data = Path.of(System.getenv("BQ_PRIVATE_DATA"));
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Logger.Sink silent = (level, message, error) -> {};
        BetterQuesting.logger.setSink(silent);
        new CommonProxy().registerExpansion();

        Path world = Files.createDirectories(dir.resolve("world/betterquesting"));
        Files.createDirectories(dir.resolve("config"));
        BQ_Settings.defaultDir = dir.resolve("config").toString();
        Files.copy(data.resolve("QuestDatabase.json"), world.resolve("QuestDatabase.json"));

        try
        {
            ItemResolver.setInstance(FabricItemResolver.load(dir.resolve("config/item_mappings.json")));
            SaveLoadHandler.INSTANCE.loadDatabases(dir.resolve("world").toFile());
            report();
        } catch(RuntimeException e)
        {
            fail("Failed with " + e.getClass().getName()); // The message may quote the book
        }
    }

    private static void report()
    {
        ItemResolver resolver = ItemResolver.getInstance();
        Map<String,Integer> missingItems = new TreeMap<>();
        Map<String,Set<Integer>> missingQuests = new TreeMap<>();
        int quests = 0, allVanilla = 0, allResolved = 0, usableVanilla = 0;

        for(DBEntry<IQuest> quest : QuestDatabase.INSTANCE.getEntries())
        {
            NBTTagCompound tag = quest.getValue().writeToNBT(new NBTTagCompound());
            quests++;
            boolean vanilla = true, resolved = true, usable = true;

            for(ItemStack item : NetItemTable.itemsIn(tag))
            {
                String namespace = namespace(item);
                boolean found = !resolver.resolve(item).isEmpty();
                vanilla &= found && namespace.equals("minecraft");
                resolved &= found;
                if(!found) missingQuests.computeIfAbsent(namespace, (k) -> new HashSet<>()).add(quest.getID());
            }

            // Only what tasks ask for and rewards give, without icons
            for(String part : new String[]{"tasks", "rewards"})
            {
                for(ItemStack item : NetItemTable.itemsIn(tag.getTag(part)))
                {
                    usable &= namespace(item).equals("minecraft") && !resolver.resolve(item).isEmpty();
                }
            }

            if(vanilla) allVanilla++;
            if(resolved) allResolved++;
            if(usable) usableVanilla++;
        }

        NBTTagList table = NetItemTable.build();
        int noMatch = 0;

        for(int i = 0; i < table.tagCount(); i++)
        {
            NBTTagCompound entry = table.getCompoundTagAt(i);

            if(entry.getTagList("live", 10).tagCount() == 0)
            {
                noMatch++;
                String id = entry.getCompoundTag("saved").getString("id");
                missingItems.merge(id.contains(":") ? id.substring(0, id.indexOf(':')) : "minecraft", 1, Integer::sum);
            }
        }

        Map<String,Integer> blocked = new TreeMap<>();

        for(DBEntry<IQuest> quest : QuestDatabase.INSTANCE.getEntries())
        {
            NBTTagCompound tag = quest.getValue().writeToNBT(new NBTTagCompound());

            for(String part : new String[]{"tasks", "rewards"})
            {
                Set<String> missing = new TreeSet<>();
                for(ItemStack item : NetItemTable.itemsIn(tag.getTag(part)))
                {
                    if(resolver.resolve(item).isEmpty()) missing.add(namespace(item));
                }
                if(missing.isEmpty()) continue;
                blocked.merge("quests with a " + part + " item without a match", 1, Integer::sum);
                if(Set.of("betterquesting", "bq_standard").containsAll(missing))
                {
                    blocked.merge("of those, only the quest mod's own items are missing in " + part, 1, Integer::sum);
                }
            }
        }

        blocked.forEach((what, n) -> System.out.println("COUNT " + what + ": " + n));
        System.out.println("COUNT quests: " + quests);
        System.out.println("COUNT quests with every item (icons too) vanilla and resolvable: " + allVanilla);
        System.out.println("COUNT quests with every item resolvable: " + allResolved);
        System.out.println("COUNT quests with every task and reward item vanilla and resolvable: " + usableVanilla);
        System.out.println("COUNT distinct items: " + table.tagCount());
        System.out.println("COUNT distinct items without a live match: " + noMatch);
        missingItems.forEach((namespace, n) -> System.out.println("MISSING " + namespace + ": " + n + " items in "
                + missingQuests.getOrDefault(namespace, Set.of()).size() + " quests"));
    }

    private static String namespace(ItemStack item)
    {
        String id = item.getItem().getRegistryName();
        return id.contains(":") ? id.substring(0, id.indexOf(':')).toLowerCase(Locale.ROOT) : "minecraft";
    }
}

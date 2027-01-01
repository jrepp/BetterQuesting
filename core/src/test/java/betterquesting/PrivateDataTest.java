package betterquesting;

import betterquesting.api.storage.BQ_Settings;
import betterquesting.compat.log.Level;
import betterquesting.handlers.SaveLoadHandler;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Round trip over real files in the directory named by BQ_PRIVATE_DATA: the five world files and the pack's
 * DefaultQuests.json. The files are copied first and only counts, JSON paths and types are ever printed.
 */
@EnabledIfEnvironmentVariable(named = "BQ_PRIVATE_DATA", matches = ".+")
class PrivateDataTest
{
    private static final List<String> WORLD = List.of("QuestDatabase.json", "QuestProgress.json",
            "QuestingParties.json", "LifeDatabase.json", "NameCache.json");

    @TempDir
    Path dir;

    private final Path data = Path.of(String.valueOf(System.getenv("BQ_PRIVATE_DATA")));
    private List<Level> logs;

    @BeforeEach
    void setUp() throws IOException
    {
        Fixtures.setUp();
        logs = Fixtures.captureLogs();
        Files.createDirectories(dir.resolve("config"));
        Files.copy(data.resolve("DefaultQuests.json"), dir.resolve("config/DefaultQuests.json"));
        BQ_Settings.defaultDir = dir.resolve("config").toString();
    }

    @Test
    void worldRoundTrip() throws IOException
    {
        Path world = Files.createDirectories(dir.resolve("world/betterquesting"));
        for(String name : WORLD) Files.copy(data.resolve(name), world.resolve(name));

        safely(() -> {
            SaveLoadHandler.INSTANCE.loadDatabases(dir.resolve("world").toFile());
            SaveLoadHandler.INSTANCE.markDirty();
            SaveLoadHandler.INSTANCE.saveDatabases();
        });

        Map<String,JsonObject> before = new HashMap<>();
        Map<String,JsonObject> after = new HashMap<>();
        List<String> differences = new ArrayList<>();

        for(String name : WORLD)
        {
            before.put(name, read(data.resolve(name)));
            after.put(name, read(world.resolve(name)));

            if(name.equals("QuestProgress.json"))
            {
                System.out.println("NORMALISED world: userProgress lists put in UUID order: " + sortUserProgress(before.get(name)));
            }

            for(String d : JsonDiff.diff(before.get(name), after.get(name))) differences.add(name + " " + d);
        }

        Map<String,Integer> countsBefore = counts(before);
        Map<String,Integer> countsAfter = counts(after);
        countsBefore.forEach((key, value) -> System.out.println("COUNT " + key + ": " + value + " -> " + countsAfter.get(key)));

        report("world", differences);
        assertEquals(countsBefore, countsAfter);
        assertEquals(List.of(), differences);
    }

    /** A new world loads the pack's quest book. The original adds "build" and turns edit mode off. */
    @Test
    void packRoundTrip() throws IOException
    {
        safely(() -> {
            SaveLoadHandler.INSTANCE.loadDatabases(dir.resolve("world").toFile());
            SaveLoadHandler.INSTANCE.saveDatabases();
        });

        JsonObject before = read(data.resolve("DefaultQuests.json"));
        JsonObject after = read(dir.resolve("world/betterquesting/QuestDatabase.json"));

        // The two changes the original makes, each applied only if it is what happened
        if(!before.has("build:8"))
        {
            assertEquals("3.5.329", after.remove("build:8").getAsString());
            System.out.println("NORMALISED pack: added $/build:8");
        }
        JsonObject props = before.getAsJsonObject("questSettings:10").getAsJsonObject("betterquesting:10");
        if(props != null && props.has("editmode:1") && props.get("editmode:1").getAsInt() != 0)
        {
            props.addProperty("editmode:1", (byte)0);
            System.out.println("NORMALISED pack: edit mode forced off");
        }

        Map<String,Integer> countsBefore = counts(Map.of("QuestDatabase.json", before));
        Map<String,Integer> countsAfter = counts(Map.of("QuestDatabase.json", after));
        countsBefore.forEach((key, value) -> System.out.println("PACKCOUNT " + key + ": " + value + " -> " + countsAfter.get(key)));

        List<String> differences = JsonDiff.diff(before, after);
        report("pack", differences);
        assertEquals(countsBefore, countsAfter);
        assertEquals(List.of(), differences);
    }

    /**
     * The one change the original makes to the world files: TaskRetrieval and the others keep userProgress in a TreeMap,
     * so entries are written in UUID order. Data written by an older build is in HashMap order. Only the order of these
     * lists is changed here, their entries are then compared as they are.
     *
     * @return the number of lists that were not in that order
     */
    private static int sortUserProgress(JsonObject progress)
    {
        int changed = 0;

        for(JsonObject quest : list(progress, "questProgress:9"))
        {
            for(JsonObject task : list(quest, "tasks:9"))
            {
                List<JsonObject> entries = list(task, "userProgress:9");
                List<JsonObject> sorted = new ArrayList<>(entries);
                sorted.sort(Comparator.comparing(e -> UUID.fromString(e.get("uuid:8").getAsString())));
                if(sorted.equals(entries)) continue;

                JsonObject list = new JsonObject();
                for(int i = 0; i < sorted.size(); i++) list.add(i + ":10", sorted.get(i));
                task.add("userProgress:9", list);
                changed++;
            }
        }

        return changed;
    }

    private void report(String what, List<String> differences)
    {
        System.out.println(what + ": " + differences.size() + " differences, log entries: "
                + Arrays.stream(Level.values()).map(l -> l + "=" + Collections.frequency(logs, l)).toList());

        // Group by path with the list positions removed
        Map<String,Integer> grouped = new TreeMap<>();
        for(String d : differences) grouped.merge(d.replaceAll("/\\d+:", "/*:").replaceAll("\\[\\d+]", "[*]"), 1, Integer::sum);
        grouped.forEach((path, n) -> System.out.println("DIFF " + n + "x " + path));

        assertFalse(logs.contains(Level.ERROR), "errors were logged");
    }

    /** Exception messages may quote the data, so only the type and the place are passed on. */
    private static void safely(Runnable action)
    {
        try
        {
            action.run();
        } catch(Exception e)
        {
            AssertionError error = new AssertionError("load or save threw " + e.getClass().getName());
            error.setStackTrace(e.getStackTrace());
            throw error;
        }
    }

    private static JsonObject read(Path file)
    {
        try
        {
            return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        } catch(Exception e)
        {
            throw new AssertionError("could not parse " + file.getFileName());
        }
    }

    /** Counted from the JSON itself, not through the ported classes. */
    private static Map<String,Integer> counts(Map<String,JsonObject> files)
    {
        Map<String,Integer> n = new TreeMap<>();
        JsonObject db = files.get("QuestDatabase.json");

        for(JsonObject quest : list(db, "questDatabase:9"))
        {
            n.merge("quests", 1, Integer::sum);
            for(JsonObject task : list(quest, "tasks:9")) n.merge("tasks " + task.get("taskID:8").getAsString(), 1, Integer::sum);
            for(JsonObject reward : list(quest, "rewards:9")) n.merge("rewards " + reward.get("rewardID:8").getAsString(), 1, Integer::sum);
        }
        n.put("quest lines", list(db, "questLines:9").size());
        n.put("quest line entries", list(db, "questLines:9").stream().mapToInt(l -> list(l, "quests:9").size()).sum());

        if(!files.containsKey("QuestProgress.json")) return n;

        Set<String> players = new HashSet<>();
        for(String key : List.of("progress entries", "completions", "claimed", "task completions", "task progress entries")) n.put(key, 0);

        for(JsonObject quest : list(files.get("QuestProgress.json"), "questProgress:9"))
        {
            n.merge("progress entries", 1, Integer::sum);

            for(JsonObject done : list(quest, "completed:9"))
            {
                players.add(done.get("uuid:8").getAsString());
                n.merge("completions", 1, Integer::sum);
                if(done.has("claimed:1") && done.get("claimed:1").getAsInt() != 0) n.merge("claimed", 1, Integer::sum);
            }

            for(JsonObject task : list(quest, "tasks:9"))
            {
                JsonObject users = task.getAsJsonObject("completeUsers:9");
                if(users != null) for(Map.Entry<String,JsonElement> user : users.entrySet())
                {
                    players.add(user.getValue().getAsString());
                    n.merge("task completions", 1, Integer::sum);
                }

                for(JsonObject progress : list(task, "userProgress:9"))
                {
                    players.add(progress.get("uuid:8").getAsString());
                    n.merge("task progress entries", 1, Integer::sum);
                }
            }
        }

        n.put("players with progress", players.size());
        n.put("parties", list(files.get("QuestingParties.json"), "parties:9").size());
        n.put("names", list(files.get("NameCache.json"), "nameCache:9").size());
        n.put("players with lives", list(files.get("LifeDatabase.json").getAsJsonObject("lifeDatabase:10"), "playerLives:9").size());
        return n;
    }

    private static List<JsonObject> list(JsonObject parent, String key)
    {
        List<JsonObject> out = new ArrayList<>();
        JsonObject list = parent.getAsJsonObject(key);
        if(list != null) list.entrySet().forEach(e -> out.add(e.getValue().getAsJsonObject()));
        return out;
    }
}

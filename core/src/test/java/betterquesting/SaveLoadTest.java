package betterquesting;

import betterquesting.api.storage.BQ_Settings;
import betterquesting.compat.log.Level;
import betterquesting.handlers.SaveLoadHandler;
import betterquesting.questing.QuestDatabase;
import betterquesting.storage.LifeDatabase;
import betterquesting.storage.NameCache;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static betterquesting.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SaveLoadTest
{
    private static final String A = "00000000-0000-0000-0000-00000000000a";

    private static final String QUESTS = "'questDatabase:9': {'0:10': {'questID:3': 0, 'preRequisites:11': [], "
            + "'properties:10': {'betterquesting:10': {'name:8': 'One'}}, "
            + "'tasks:9': {'0:10': {'taskID:8': 'bq_standard:checkbox', 'index:3': 0}}, 'rewards:9': {}}}, "
            + "'questLines:9': {'0:10': {'lineID:3': 0, 'order:3': 0, 'properties:10': {}, 'quests:9': {'0:10': {'id:3': 0, 'x:3': 0, 'y:3': 0, 'sizeX:3': 24, 'sizeY:3': 24}}}}";

    @TempDir
    Path dir;

    private List<Level> logs;

    @BeforeEach
    void setUp()
    {
        Fixtures.setUp();
        logs = captureLogs();
        BQ_Settings.defaultDir = dir.resolve("config").toString();
    }

    private void write(Path file, String text) throws IOException
    {
        Files.createDirectories(file.getParent());
        Files.writeString(file, json(text).toString());
    }

    private static JsonObject read(Path file) throws IOException
    {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    @Test
    void worldFilesRoundTripAndDefaultsAreAddedAsInTheOriginal() throws IOException
    {
        Path world = dir.resolve("world/betterquesting");
        write(world.resolve("QuestDatabase.json"), "{'format:8': '2.0.0', 'build:8': '3.5.329', 'questSettings:10': {}, " + QUESTS + "}");
        write(world.resolve("QuestProgress.json"), "{'questProgress:9': {'0:10': {'questID:3': 0, "
                + "'completed:9': {'0:10': {'uuid:8': '" + A + "', 'claimed:1': 1, 'timestamp:4': 12}}, "
                + "'tasks:9': {'0:10': {'taskID:8': 'bq_standard:checkbox', 'index:3': 0, 'completeUsers:9': {'0:8': '" + A + "'}}}}}}");
        write(world.resolve("QuestingParties.json"), "{'parties:9': {}}");
        write(world.resolve("LifeDatabase.json"), "{'lifeDatabase:10': {'playerLives:9': {'0:10': {'uuid:8': '" + A + "', 'lives:3': 2}}}}");
        write(world.resolve("NameCache.json"), "{'nameCache:9': {'0:10': {'uuid:8': '" + A + "', 'name:8': 'Alice', 'isOP:1': 0}}}");

        SaveLoadHandler.INSTANCE.loadDatabases(dir.resolve("world").toFile());
        assertEquals(2, LifeDatabase.INSTANCE.getLives(ALICE));
        assertEquals("Alice", NameCache.INSTANCE.getName(ALICE));
        assertTrue(QuestDatabase.INSTANCE.getValue(0).hasClaimed(ALICE));

        List<String> names = List.of("QuestProgress.json", "QuestingParties.json", "LifeDatabase.json", "NameCache.json");
        java.util.Map<String,JsonObject> before = new java.util.HashMap<>();
        for(String name : names) before.put(name, read(world.resolve(name)));

        SaveLoadHandler.INSTANCE.markDirty();
        SaveLoadHandler.INSTANCE.saveDatabases();

        for(String name : names) assertEquals(List.of(), JsonDiff.diff(before.get(name), read(world.resolve(name))), name);
        // Settings and quest properties which were absent are filled in with their defaults
        JsonObject saved = read(world.resolve("QuestDatabase.json"));
        assertTrue(saved.getAsJsonObject("questSettings:10").getAsJsonObject("betterquesting:10").has("editmode:1"));
        assertTrue(saved.toString().contains("\"tasklogic:8\":\"AND\""));
        assertFalse(logs.contains(Level.ERROR));

        // A second save of what was saved changes nothing
        SaveLoadHandler.INSTANCE.loadDatabases(dir.resolve("world").toFile());
        SaveLoadHandler.INSTANCE.markDirty();
        SaveLoadHandler.INSTANCE.saveDatabases();
        assertEquals(List.of(), JsonDiff.diff(saved, read(world.resolve("QuestDatabase.json"))));
    }

    @Test
    void newWorldStartsFromTheDefaultQuestsWithEditModeOff() throws IOException
    {
        write(dir.resolve("config/DefaultQuests.json"), "{'format:8': '2.0.0', 'questSettings:10': {'betterquesting:10': {'editmode:1': 1}}, " + QUESTS + "}");

        SaveLoadHandler.INSTANCE.loadDatabases(dir.resolve("world").toFile());
        SaveLoadHandler.INSTANCE.saveDatabases();

        JsonObject saved = read(dir.resolve("world/betterquesting/QuestDatabase.json"));
        assertEquals("3.5.329", saved.get("build:8").getAsString());
        assertEquals(0, saved.getAsJsonObject("questSettings:10").getAsJsonObject("betterquesting:10").get("editmode:1").getAsInt());
    }

    @Test
    void legacyFormatIsRefused() throws IOException
    {
        write(dir.resolve("world/betterquesting/QuestDatabase.json"), "{'questDatabase:9': {}}");
        assertThrows(IllegalStateException.class, () -> SaveLoadHandler.INSTANCE.loadDatabases(dir.resolve("world").toFile()));
    }
}

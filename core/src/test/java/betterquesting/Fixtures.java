package betterquesting;

import betterquesting.api.utils.NBTConverter;
import betterquesting.compat.log.Level;
import betterquesting.compat.log.Logger;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.core.BetterQuesting;
import betterquesting.handlers.SaveLoadHandler;
import bq_standard.core.BQ_Standard;
import bq_standard.core.proxies.CommonProxy;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Shared set up. All data here is invented. */
final class Fixtures
{
    static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    private static final CommonProxy EXPANSION = new CommonProxy();

    static void setUp()
    {
        EXPANSION.registerExpansion();
        SaveLoadHandler.INSTANCE.unloadDatabases();
    }

    /** Collects log levels instead of printing messages, which may quote data. */
    static List<Level> captureLogs()
    {
        List<Level> levels = new ArrayList<>();
        Logger.Sink sink = (level, message, error) -> levels.add(level);
        BetterQuesting.logger.setSink(sink);
        BQ_Standard.logger.setSink(sink);
        return levels;
    }

    /** JSON written with single quotes, so that it stays readable here. */
    static JsonObject json(String text)
    {
        return JsonParser.parseString(text.replace('\'', '"')).getAsJsonObject();
    }

    static NBTTagCompound nbt(String text)
    {
        return NBTConverter.JSONtoNBT_Object(json(text), new NBTTagCompound(), true);
    }

    static JsonObject toJson(NBTTagCompound tag)
    {
        return NBTConverter.NBTtoJSON_Compound(tag, new JsonObject(), true);
    }
}

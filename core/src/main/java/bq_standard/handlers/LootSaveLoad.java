package bq_standard.handlers;

import betterquesting.api.storage.BQ_Settings;
import betterquesting.api.utils.JsonHelper;
import betterquesting.api.utils.NBTConverter;
import betterquesting.compat.nbt.NBTTagCompound;
import bq_standard.rewards.loot.LootRegistry;
import com.google.gson.JsonObject;

import java.io.File;

public class LootSaveLoad
{
    public static LootSaveLoad INSTANCE = new LootSaveLoad();

    private File worldDir;

    /** @param rootDir the world directory */
    public void LoadLoot(File rootDir)
    {
        UnloadLoot();

        File f1 = new File(rootDir, "QuestLoot.json");
        if(!f1.exists()) f1 = new File(BQ_Settings.defaultDir, "DefaultLoot.json");

        JsonObject j1 = JsonHelper.ReadFromFile(f1); // Throws on an unreadable file, which leaves worldDir unset
        NBTTagCompound nbt = NBTConverter.JSONtoNBT_Object(j1, new NBTTagCompound(), true);
        LootRegistry.INSTANCE.readFromNBT(nbt, false);
        worldDir = rootDir;
    }

    public void SaveLoot()
    {
        if(worldDir == null) return;

        File file = new File(worldDir, "QuestLoot.json");
        // The original wrote an empty file, which then hid a DefaultLoot.json that the pack added later
        if(LootRegistry.INSTANCE.size() <= 0 && !file.exists()) return;

        NBTTagCompound json = LootRegistry.INSTANCE.writeToNBT(new NBTTagCompound(), null);
        JsonHelper.WriteToFile(file, NBTConverter.NBTtoJSON_Compound(json, new JsonObject(), true));
    }

    public void UnloadLoot()
    {
        worldDir = null;
        LootRegistry.INSTANCE.reset();
    }
}

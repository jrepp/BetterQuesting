package betterquesting.handlers;

import betterquesting.api.utils.UnreadableFileException;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.storage.BQ_Settings;
import betterquesting.api.utils.JsonHelper;
import betterquesting.api.utils.NBTConverter;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.core.BetterQuesting;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.QuestLineDatabase;
import betterquesting.questing.party.PartyInvitations;
import betterquesting.questing.party.PartyManager;
import betterquesting.storage.LifeDatabase;
import betterquesting.storage.NameCache;
import betterquesting.storage.QuestSettings;
import com.google.gson.JsonObject;

import java.io.File;

public class SaveLoadHandler
{
    public static SaveLoadHandler INSTANCE = new SaveLoadHandler();

    private boolean hasUpdate = false;
    private boolean isDirty = false;
    private boolean loaded = false;

    public boolean hasUpdate()
    {
        return this.hasUpdate;
    }

    public void resetUpdate()
    {
        this.hasUpdate = false;
    }

    public void markDirty()
    {
        this.isDirty = true;
    }

    /**
     * @param rootDir the world directory, which holds the "betterquesting" folder. The original took the server.
     */
    public void loadDatabases(File rootDir)
    {
        unloadDatabases();

        try
        {
            readDatabases(rootDir);
            loaded = true;
        } catch(RuntimeException e)
        {
            unloadDatabases(); // So that nothing half read can be saved
            throw e;
        }
    }

    public boolean isLoaded()
    {
        return loaded;
    }

    private void readDatabases(File rootDir)
    {
        QuestSettings.INSTANCE.reset();
        QuestDatabase.INSTANCE.reset();
        QuestLineDatabase.INSTANCE.reset();
        LifeDatabase.INSTANCE.reset();
        NameCache.INSTANCE.reset();

        hasUpdate = false;

        BQ_Settings.curWorldDir = new File(rootDir, "betterquesting");

        File fileDatabase = new File(BQ_Settings.curWorldDir, "QuestDatabase.json");
        File fileProgress = new File(BQ_Settings.curWorldDir, "QuestProgress.json");
        File fileParties = new File(BQ_Settings.curWorldDir, "QuestingParties.json");
        File fileLives = new File(BQ_Settings.curWorldDir, "LifeDatabase.json");
        File fileNames = new File(BQ_Settings.curWorldDir, "NameCache.json");

        // === CONFIG ===

        boolean useDef = !fileDatabase.exists();
        int packVer = 0;
        String packName = "";

        if(useDef) // LOAD DEFAULTS
        {
            fileDatabase = new File(BQ_Settings.defaultDir, "DefaultQuests.json");
            isDirty = true;
        } else
        {
            JsonObject defTmp = JsonHelper.ReadFromFile(new File(BQ_Settings.defaultDir, "DefaultQuests.json"));
            QuestSettings tmpSettings = new QuestSettings();
            tmpSettings.readFromNBT(NBTConverter.JSONtoNBT_Object(defTmp, new NBTTagCompound(), true).getCompoundTag("questSettings"));
            packVer = tmpSettings.getProperty(NativeProps.PACK_VER);
            packName = tmpSettings.getProperty(NativeProps.PACK_NAME);
        }

        JsonObject j1 = read(fileDatabase, "questDatabase");

        NBTTagCompound nbt1 = NBTConverter.JSONtoNBT_Object(j1, new NBTTagCompound(), true);

        String fVer = nbt1.hasKey("format", 8) ? nbt1.getString("format") : "0.0.0";
        String bVer = nbt1.getString("build");
        String cVer = BetterQuesting.VERSION;

        // The loader for files older than format 2.0.0 is not ported. Reading them as current would lose data.
        if(fVer.equals("0.0.0") && !j1.entrySet().isEmpty())
        {
            throw new IllegalStateException("Quest database has the legacy format, which is not ported");
        }

        if(!cVer.equalsIgnoreCase(bVer) && !useDef) // RUN BACKUPS
        {
            String fsVer = JsonHelper.makeFileNameSafe(bVer);

            if(fsVer.length() <= 0) fsVer = "pre-251";

            BetterQuesting.logger.warn("BetterQuesting has been updated to from \"" + fsVer + "\" to \"" + cVer + "\"! Creating back ups...");

            JsonHelper.CopyPaste(fileDatabase,  new File(BQ_Settings.curWorldDir + "/backup/" + fsVer, "QuestDatabase_backup_" + fsVer + ".json"));
            JsonHelper.CopyPaste(fileProgress,  new File(BQ_Settings.curWorldDir + "/backup/" + fsVer, "QuestProgress_backup_" + fsVer + ".json"));
            JsonHelper.CopyPaste(fileParties,   new File(BQ_Settings.curWorldDir + "/backup/" + fsVer, "QuestingParties_backup_" + fsVer + ".json"));
            JsonHelper.CopyPaste(fileNames,     new File(BQ_Settings.curWorldDir + "/backup/" + fsVer, "NameCache_backup_" + fsVer + ".json"));
            JsonHelper.CopyPaste(fileLives,     new File(BQ_Settings.curWorldDir + "/backup/" + fsVer, "LifeDatabase_backup_" + fsVer + ".json"));
        }

        QuestSettings.INSTANCE.readFromNBT(nbt1.getCompoundTag("questSettings"));
        QuestDatabase.INSTANCE.readFromNBT(nbt1.getTagList("questDatabase", 10), false);
        QuestLineDatabase.INSTANCE.readFromNBT(nbt1.getTagList("questLines", 10), false);

        if(useDef) QuestSettings.INSTANCE.setProperty(NativeProps.EDIT_MODE, false); // Force edit off

        hasUpdate = packName.equals(QuestSettings.INSTANCE.getProperty(NativeProps.PACK_NAME)) && packVer > QuestSettings.INSTANCE.getProperty(NativeProps.PACK_VER);

        // === PROGRESS ===

        JsonObject j2 = read(fileProgress, "questProgress");
        NBTTagCompound nbt2 = NBTConverter.JSONtoNBT_Object(j2, new NBTTagCompound(), true);
        QuestDatabase.INSTANCE.readProgressFromNBT(nbt2.getTagList("questProgress", 10), false);

        // === PARTIES ===

        JsonObject j3 = read(fileParties, "parties");

        NBTTagCompound nbt3 = NBTConverter.JSONtoNBT_Object(j3, new NBTTagCompound(), true);
        PartyManager.INSTANCE.readFromNBT(nbt3.getTagList("parties", 10), false);

        // === NAMES ===

        JsonObject j4 = read(fileNames, "nameCache");

        NBTTagCompound nbt4 = NBTConverter.JSONtoNBT_Object(j4, new NBTTagCompound(), true);
        NameCache.INSTANCE.readFromNBT(nbt4.getTagList("nameCache", 10), false);

        // === LIVES ===

        JsonObject j5 = read(fileLives, "lifeDatabase");

        NBTTagCompound nbt5 = NBTConverter.JSONtoNBT_Object(j5, new NBTTagCompound(), true);
        LifeDatabase.INSTANCE.readFromNBT(nbt5.getCompoundTag("lifeDatabase"), false);

        BetterQuesting.logger.info("Loaded " + QuestDatabase.INSTANCE.size() + " quests");
        BetterQuesting.logger.info("Loaded " + QuestLineDatabase.INSTANCE.size() + " quest lines");
        BetterQuesting.logger.info("Loaded " + PartyManager.INSTANCE.size() + " parties");
        BetterQuesting.logger.info("Loaded " + NameCache.INSTANCE.size() + " names");
    }

    // Valid JSON that is not what the file should hold would also be lost by the next save
    private static JsonObject read(File file, String section)
    {
        JsonObject json = JsonHelper.ReadFromFile(file);

        if(file.exists() && json.keySet().stream().noneMatch((key) -> key.equals(section) || key.startsWith(section + ":")))
        {
            throw new UnreadableFileException(file, "it has no \"" + section + "\" section", null);
        }

        return json;
    }

    /** Does nothing unless the databases were loaded completely. */
    public void saveDatabases()
    {
        if(!loaded) return;

        // === CONFIG ===

        if(isDirty || QuestSettings.INSTANCE.getProperty(NativeProps.EDIT_MODE))
        {
            NBTTagCompound jsonCon = new NBTTagCompound();

            jsonCon.setTag("questSettings", QuestSettings.INSTANCE.writeToNBT(new NBTTagCompound()));
            jsonCon.setTag("questDatabase", QuestDatabase.INSTANCE.writeToNBT(new NBTTagList(), null));
            jsonCon.setTag("questLines", QuestLineDatabase.INSTANCE.writeToNBT(new NBTTagList(), null));

            jsonCon.setString("format", BetterQuesting.FORMAT);
            jsonCon.setString("build", BetterQuesting.VERSION);

            JsonHelper.WriteToFile(new File(BQ_Settings.curWorldDir, "QuestDatabase.json"), NBTConverter.NBTtoJSON_Compound(jsonCon, new JsonObject(), true));
        }

        // === PROGRESS ===

        NBTTagCompound jsonProg = new NBTTagCompound();
        jsonProg.setTag("questProgress", QuestDatabase.INSTANCE.writeProgressToNBT(new NBTTagList(), null));
        JsonHelper.WriteToFile(new File(BQ_Settings.curWorldDir, "QuestProgress.json"), NBTConverter.NBTtoJSON_Compound(jsonProg, new JsonObject(), true));

        // === PARTIES ===

        NBTTagCompound jsonP = new NBTTagCompound();
        jsonP.setTag("parties", PartyManager.INSTANCE.writeToNBT(new NBTTagList(), null));
        JsonHelper.WriteToFile(new File(BQ_Settings.curWorldDir, "QuestingParties.json"), NBTConverter.NBTtoJSON_Compound(jsonP, new JsonObject(), true));

        // === NAMES ===

        NBTTagCompound jsonN = new NBTTagCompound();
        jsonN.setTag("nameCache", NameCache.INSTANCE.writeToNBT(new NBTTagList(), null));
        JsonHelper.WriteToFile(new File(BQ_Settings.curWorldDir, "NameCache.json"), NBTConverter.NBTtoJSON_Compound(jsonN, new JsonObject(), true));

        // === LIVES ===

        NBTTagCompound jsonL = new NBTTagCompound();
        jsonL.setTag("lifeDatabase", LifeDatabase.INSTANCE.writeToNBT(new NBTTagCompound(), null));
        JsonHelper.WriteToFile(new File(BQ_Settings.curWorldDir, "LifeDatabase.json"), NBTConverter.NBTtoJSON_Compound(jsonL, new JsonObject(), true));

        isDirty = false;
    }

    public void unloadDatabases()
    {
        BQ_Settings.curWorldDir = null;
        hasUpdate = false;
        isDirty = false;
        loaded = false;

        QuestSettings.INSTANCE.reset();
        QuestDatabase.INSTANCE.reset();
        QuestLineDatabase.INSTANCE.reset();
        LifeDatabase.INSTANCE.reset();
        NameCache.INSTANCE.reset();
        PartyInvitations.INSTANCE.reset();
        PartyManager.INSTANCE.reset();
    }
}

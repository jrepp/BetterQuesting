package betterquesting.api.utils;

import betterquesting.api.api.QuestingAPI;
import com.google.gson.*;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.mc.FluidStack;
import java.nio.charset.StandardCharsets;
import betterquesting.compat.mc.ChatAllowedCharacters;
import betterquesting.compat.log.Level;

import betterquesting.compat.annotation.Nonnull;
import java.io.*;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;

/**
 * Used to read JSON data with pre-made checks for null entries and casting.
 * Missing entries will return a default/blank value instead of null without
 * editing the parent JSON.<br>
 * In the event the requested item, fluid or entity is missing, a place holder will be substituted
 */
public class JsonHelper
{
	public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	
	public static JsonArray GetArray(@Nonnull JsonObject json, @Nonnull String id)
	{
		if(json.get(id) instanceof JsonArray)
		{
			return json.get(id).getAsJsonArray();
		} else
		{
			return new JsonArray();
		}
	}
	
	public static JsonObject GetObject(@Nonnull JsonObject json, @Nonnull String id)
	{
		if(json.get(id) instanceof JsonObject)
		{
			return json.get(id).getAsJsonObject();
		} else
		{
			return new JsonObject();
		}
	}
	
	public static String GetString(@Nonnull JsonObject json, @Nonnull String id, String def)
	{
		if(json.get(id) instanceof JsonPrimitive && json.get(id).getAsJsonPrimitive().isString())
		{
			return json.get(id).getAsString();
		} else
		{
			return def;
		}
	}
	
	public static Number GetNumber(@Nonnull JsonObject json, @Nonnull String id, Number def)
	{
		if(json.get(id) instanceof JsonPrimitive)
		{
			try
			{
				return json.get(id).getAsNumber();
			} catch(Exception e)
			{
				return def;
			}
		} else
		{
			return def;
		}
	}
	
	public static boolean GetBoolean(@Nonnull JsonObject json, @Nonnull String id, boolean def)
	{
		if(json.get(id) instanceof JsonPrimitive)
		{
			try
			{
				return json.get(id).getAsBoolean();
			} catch(Exception e)
			{
				return def;
			}
		} else
		{
			return def;
		}
	}
	
	@SuppressWarnings("unchecked")
	public static ArrayList<JsonElement> GetUnderlyingArray(JsonArray array)
	{
		try
		{
			Field field = JsonArray.class.getDeclaredField("elements");
			field.setAccessible(true);
			
			return (ArrayList<JsonElement>)field.get(array);
		} catch(Exception e)
		{
			QuestingAPI.getLogger().log(Level.ERROR, "Unable to retrieve underlying JsonArray:", e);
		}
		
		return null;
	}
	
	public static void ClearCompoundTag(@Nonnull NBTTagCompound tag)
	{
		ArrayList<String> list = new ArrayList<>(tag.getKeySet());
		list.forEach(tag::removeTag);
	}
	
	@SuppressWarnings("ResultOfMethodCallIgnored")
    public static void CopyPaste(File fileIn, File fileOut)
	{
		if(!fileIn.exists()) return;
		
		try
		{
		    if(fileOut.getParentFile() != null) fileOut.getParentFile().mkdirs();
		    Files.copy(fileIn.toPath(), fileOut.toPath(), StandardCopyOption.REPLACE_EXISTING);
		} catch(Exception e)
		{
			QuestingAPI.getLogger().log(Level.ERROR, "Failed copy paste", e);
		}
	}
	
	public static String makeFileNameSafe(String s)
	{
		for(char c : ChatAllowedCharacters.ILLEGAL_FILE_CHARACTERS)
		{
			s = s.replace(c, '_');
		}
		
		return s;
	}
	
	/**
	 * Use this for quests instead of converter NBT because this doesn't use ID numbers
	 */
	public static NBTTagCompound ItemStackToJson(BigItemStack stack, NBTTagCompound nbt)
	{
		if(stack != null) stack.writeToNBT(nbt);
		return nbt;
	}

    public static JsonObject ReadFromFile(File file)
    {
        if(file == null || !file.exists()) return new JsonObject();

        // NOTE: These are now split due to an edge case in the previous implementation where resource leaking can occur should the outer constructor fail
        try(FileInputStream fis = new FileInputStream(file); InputStreamReader fr = new InputStreamReader(fis, StandardCharsets.UTF_8))
        {
            return GSON.fromJson(fr, JsonObject.class);
        } catch(Exception e)
        {
            QuestingAPI.getLogger().log(Level.ERROR, "An error occured while loading JSON from file:", e);

            int i = 0;
            File bkup = new File(file.getParent(), "malformed_" + file.getName() + i + ".json");

            while(bkup.exists())
            {
                bkup = new File(file.getParent(), "malformed_" + file.getName() + (++i) + ".json");
            }

            QuestingAPI.getLogger().log(Level.ERROR, "Creating backup at: " + bkup.getAbsolutePath());
            CopyPaste(file, bkup);

            return new JsonObject(); // Just a safety measure against NPEs
        }
    }

    @SuppressWarnings("ResultOfMethodCallIgnored")
    public static void WriteToFile(File file, JsonObject jObj)
    {
        final File tmp = new File(file.getAbsolutePath() + ".tmp");

        try
        {
            if(tmp.exists())
            {
                tmp.delete();
            } else if(tmp.getParentFile() != null)
            {
                tmp.getParentFile().mkdirs();
            }

            tmp.createNewFile();
        } catch(Exception e)
        {
            QuestingAPI.getLogger().error("An error occured while saving JSON to file (Directory setup):", e);
            return;
        }

        // NOTE: These are now split due to an edge case in the previous implementation where resource leaking can occur should the outer constructor fail
        try(FileOutputStream fos = new FileOutputStream(tmp); OutputStreamWriter fw = new OutputStreamWriter(fos, StandardCharsets.UTF_8))
        {
            // Attempt writing
            GSON.toJson(jObj, fw);
            fw.flush();
        } catch(Exception e)
        {
            QuestingAPI.getLogger().error("An error occured while saving JSON to file (File write):", e);
            return;
        }

        // NOTE: These are now split due to an edge case in the previous implementation where resource leaking can occur should the outer constructor fail
        try(FileInputStream fis = new FileInputStream(tmp); InputStreamReader fr = new InputStreamReader(fis, StandardCharsets.UTF_8))
        {
            // Readback what we wrote to validate it
            GSON.fromJson(fr, JsonObject.class);
        } catch(Exception e)
        {
            QuestingAPI.getLogger().error("An error occured while saving JSON to file (Validation check):", e);
            return;
        }

        try
        {
            if(file.exists()) file.delete();
            tmp.renameTo(file);
        } catch(Exception e)
        {
            QuestingAPI.getLogger().error("An error occured while saving JSON to file (Temp copy):", e);
        }
    }

    /**
     * Converts a JsonObject to an ItemStack. Unlike the original, no item registry is asked and no placeholder is
     * made: the id is kept as it is, whether or not the item still exists.
     */
    public static BigItemStack JsonToItemStack(NBTTagCompound nbt)
    {
        return new BigItemStack(nbt);
    }

    public static FluidStack JsonToFluidStack(NBTTagCompound json)
    {
        String name = json.hasKey("FluidName", 8) ? json.getString("FluidName") : "water";
        int amount = json.getInteger("Amount");

        FluidStack stack = new FluidStack(name, amount); // No placeholder, the name is kept as it is
        if(json.hasKey("Tag", 10)) stack.tag = json.getCompoundTag("Tag");
        return stack;
    }

    public static NBTTagCompound FluidStackToJson(FluidStack stack, NBTTagCompound json)
    {
        if(stack == null) return json;
        json.setString("FluidName", stack.getFluidName());
        json.setInteger("Amount", stack.amount);
        if(stack.tag != null) json.setTag("Tag", stack.tag);
        return json;
    }
}

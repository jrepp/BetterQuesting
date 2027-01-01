package betterquesting.compat.gui;

import betterquesting.api.utils.BigItemStack;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.OreDictionary;
import bq_standard.NbtBlockType;
import betterquesting.compat.nbt.NBTTagCompound;

/** What core's ItemStack cannot answer by itself. */
public final class ItemNames
{
    public static String getDisplayName(ItemStack stack)
    {
        return QuestGui.backend().itemName(stack);
    }

    /** NbtBlockType.getItemStack of the original. */
    public static BigItemStack getItemStack(NbtBlockType type)
    {
        BigItemStack stack = new BigItemStack(type.b, type.n, type.m < 0 ? OreDictionary.WILDCARD_VALUE : type.m);
        stack.setOreDict(type.oreDict);
        stack.SetTagCompound(type.tags);
        return stack;
    }

    /** The id as saved, such as "minecraft:stone", or a number in very old files. */
    public static String getId(ItemStack stack)
    {
        NBTTagCompound nbt = stack.writeToNBT(new NBTTagCompound());
        return nbt.hasKey("id", 99) ? String.valueOf(nbt.getInteger("id")) : nbt.getString("id");
    }
}

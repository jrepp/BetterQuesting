package bq_standard.rewards;

import betterquesting.api.api.QuestingAPI;
import betterquesting.api.utils.BigItemStack;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.nbt.NBTTagCompound;
import bq_standard.NBTReplaceUtil;

import java.util.List;

/** The part the item and choice rewards shared in the original: fill in the player, split into stacks, hand out. */
public final class GiveItems
{
    static void give(EntityPlayer player, BigItemStack reward)
    {
        BigItemStack stack = reward.copy();
        NBTTagCompound tag = stack.GetTagCompound();

        if(tag != null) // The names are filled in before the item is translated
        {
            stack.SetTagCompound(NBTReplaceUtil.replaceStrings(tag, "VAR_NAME", player.getName()));
            stack.SetTagCompound(NBTReplaceUtil.replaceStrings(stack.GetTagCompound(), "VAR_UUID", QuestingAPI.getQuestingUUID(player).toString()));
        }

        handOut(player, stack);
    }

    /**
     * Translates a saved stack and gives it to the player.
     *
     * @return what was given, as a live item with the whole count, or null if the item has no match
     */
    public static BigItemStack handOut(EntityPlayer player, BigItemStack stack)
    {
        List<ItemStack> live = ItemResolver.getInstance().resolve(stack.getBaseStack());
        if(live.isEmpty()) return null;

        ItemStack first = live.get(0).copy();
        // A wildcard damage means any, so give an unused one
        if(first.getItemDamage() == Short.MAX_VALUE) first.setItemDamage(0);

        int count = 0;

        for(ItemStack s : stack.getCombinedStacks(first, ItemResolver.getInstance().getMaxStackSize(first)))
        {
            count += s.getCount();
            addToInventory(player, s);
        }

        BigItemStack given = new BigItemStack(first);
        given.stackSize = count;
        return given;
    }

    /** Gives a live stack, and drops what does not fit. */
    public static void addToInventory(EntityPlayer player, ItemStack live)
    {
        ItemStack stack = live.copy();
        player.getInventory().addItemStackToInventory(stack);

        // The original lost what did not fit of a stack that only fit in part
        if(!stack.isEmpty()) player.dropItem(stack);
    }
}

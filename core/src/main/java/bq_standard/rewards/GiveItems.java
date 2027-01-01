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
final class GiveItems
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

        List<ItemStack> live = ItemResolver.getInstance().resolve(stack.getBaseStack());
        if(live.isEmpty()) return;

        ItemStack first = live.get(0).copy();
        // A wildcard damage means any, so give an unused one
        if(first.getItemDamage() == Short.MAX_VALUE) first.setItemDamage(0);

        for(ItemStack s : stack.getCombinedStacks(first, ItemResolver.getInstance().getMaxStackSize(first)))
        {
            player.getInventory().addItemStackToInventory(s);

            // The original lost what did not fit of a stack that only fit in part
            if(!s.isEmpty()) player.dropItem(s);
        }
    }
}

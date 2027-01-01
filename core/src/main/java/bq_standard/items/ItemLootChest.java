package bq_standard.items;

import betterquesting.api.utils.BigItemStack;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.mc.EnumHand;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import bq_standard.network.handlers.NetLootClaim;
import bq_standard.rewards.GiveItems;
import bq_standard.rewards.loot.LootGroup;
import bq_standard.rewards.loot.LootRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

/**
 * What right clicking a loot chest does. The damage value picks the loot: 0 to 100 is a rarity, 101 a random rarity,
 * 103 a vanilla loot table and 104 a fixed list, both named in the tag. 102, and anything higher, opened the editor.
 * <p>
 * The original gave what it rolled, even nothing or a placeholder, and took the chest. Here items without a match are
 * left out of the roll, and a chest that would give nothing is kept.
 */
public final class ItemLootChest
{
    private static final Random itemRand = new Random();

    private static final Predicate<BigItemStack> EXISTS = (stack) -> !ItemResolver.getInstance().resolve(stack.getBaseStack()).isEmpty();

    /**
     * @param tag the tag of the held chest
     * @return true if the chest was opened, and one has to be taken from a player outside creative mode
     */
    public static boolean onItemRightClick(EntityPlayer player, EnumHand hand, int damage, NBTTagCompound tag)
    {
        return onItemRightClick(player, hand, damage, tag, itemRand);
    }

    public static boolean onItemRightClick(EntityPlayer player, EnumHand hand, int damage, NBTTagCompound tag, Random rand)
    {
        if(hand != EnumHand.MAIN_HAND) return false;

        String title;
        List<BigItemStack> loot = new ArrayList<>();
        List<BigItemStack> given = new ArrayList<>();

        if(damage == 104)
        {
            title = tag.getString("fixedLootName");
            NBTTagList lootList = tag.getTagList("fixedLootList", 10);

            for(int i = 0; i < lootList.tagCount(); i++)
            {
                BigItemStack stack = new BigItemStack(lootList.getCompoundTagAt(i));
                if(EXISTS.test(stack)) loot.add(stack);
            }
        } else if(damage == 103)
        {
            title = "Loot";
            String table = tag.hasKey("loottable", 8) ? tag.getString("loottable") : "minecraft:chests/simple_dungeon";

            // These are current items already
            for(ItemStack stack : player.rollLootTable(table))
            {
                given.add(new BigItemStack(stack));
                GiveItems.addToInventory(player, stack);
            }
        } else if(damage >= 102)
        {
            if(player.isOp()) player.sendMessage("betterquesting.refuse.editing");
            return false;
        } else
        {
            float rarity = damage == 101 ? rand.nextFloat() : Math.max(0, Math.min(damage, 100)) / 100F;
            LootGroup group = LootRegistry.INSTANCE.getWeightedGroup(rarity, rand, (g) -> g.canReward(EXISTS));
            title = group == null ? "" : group.name;
            if(group != null) loot.addAll(group.getRandomReward(rand, EXISTS));
        }

        for(BigItemStack stack : loot)
        {
            BigItemStack live = GiveItems.handOut(player, stack);
            if(live != null) given.add(live);
        }

        if(given.isEmpty())
        {
            player.sendMessage("bq_standard.loot.nothing");
            return false;
        }

        NetLootClaim.sendReward(player, title, given);
        return true;
    }

    private ItemLootChest() {}
}

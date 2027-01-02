package betterquesting.server;

import betterquesting.compat.mc.EnumHand;
import betterquesting.compat.mc.ItemStack;
import betterquesting.items.ItemExtraLife;
import betterquesting.items.QuestItems;
import bq_standard.items.ItemLootChest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

import java.util.Map;
import java.util.WeakHashMap;

/** Right clicking one of the mod's items, and telling them from the items they are made of. */
public final class QuestItemUse
{
    private static final Map<ServerPlayer, Integer> LAST_USE = new WeakHashMap<>();

    public static boolean isQuestItem(net.minecraft.world.item.ItemStack stack)
    {
        CompoundTag tag = Stacks.ownTag(stack);
        return tag.getCompound("bq_standard").contains("loot_chest") || tag.getCompound("betterquesting").contains("extra_life");
    }

    /**
     * The player right clicked with this hand. Nothing happens unless it holds one of the items. One click can arrive as
     * two packets, so a second use within a tick of one that did something is left out.
     */
    public static void use(ServerPlayer player, InteractionHand hand)
    {
        net.minecraft.world.item.ItemStack held = player.getItemInHand(hand);
        ServerBridge bridge = ServerBridge.get();
        if(bridge == null || player.isSpectator() || !isQuestItem(held)) return;

        int tick = player.server.getTickCount();
        Integer last = LAST_USE.get(player);

        if(last == null || tick - last > 1)
        {
            LivePlayer wrapper = bridge.wrap(player);
            ItemStack stack = Stacks.toCompat(held);
            EnumHand side = hand == InteractionHand.MAIN_HAND ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
            // What the chest gives goes into the inventory, so hold on to the stack that was used
            int chest = QuestItems.lootChest(stack);
            boolean used = chest >= 0
                    ? ItemLootChest.onItemRightClick(wrapper, side, chest, stack.getTagCompound())
                    : ItemExtraLife.onItemRightClick(wrapper, side, QuestItems.extraLife(stack));

            if(used)
            {
                LAST_USE.put(player, tick);
                if(!player.getAbilities().instabuild) held.shrink(1);
            }
        }

        // A client without the mod guesses that a chest was placed
        player.containerMenu.sendAllDataToRemote();
    }

    private QuestItemUse() {}
}

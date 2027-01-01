package bq_standard.network.handlers;

import betterquesting.api.utils.BigItemStack;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * What came out of a loot chest. The stacks are live ones, with current ids, not saved ones. A client without the mod
 * gets a chat message and the sound instead.
 */
public class NetLootClaim
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("bq_standard:loot_claim");

    public static void sendReward(EntityPlayer player, String title, List<BigItemStack> items)
    {
        if(!player.hasQuestClient())
        {
            String list = items.stream()
                    .map((stack) -> stack.stackSize + "x " + ItemResolver.getInstance().getName(stack.getBaseStack()))
                    .collect(Collectors.joining(", "));
            player.playSound("minecraft:block.chest.open");
            player.sendMessage("bq_standard.loot.won", title, list);
            return;
        }

        NBTTagCompound payload = new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        for(BigItemStack stack : items)
        {
            list.appendTag(stack.writeToNBT(new NBTTagCompound()));
        }
        payload.setTag("rewards", list);
        payload.setString("title", title);
        PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, player);
    }

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (data) -> {
            List<BigItemStack> rewards = new ArrayList<>();
            NBTTagList list = data.getTagList("rewards", 10);

            for(int i = 0; i < list.tagCount(); i++)
            {
                rewards.add(new BigItemStack(list.getCompoundTagAt(i)));
            }

            PacketTypeRegistry.INSTANCE.getClientEvents().loot(data.getString("title"), rewards);
        });
    }
}

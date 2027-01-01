package betterquesting.network.handlers;

import betterquesting.network.PacketTypeRegistry;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.EntityPlayer;
import betterquesting.network.PacketSender;
import betterquesting.compat.mc.ItemStack;

public class NetNotices
{
    // TODO: Convert over to inbox system in future
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:notification");

    public static void sendNotice(EntityPlayer[] players, ItemStack icon, String mainText, String subText, String sound)
    {
        NBTTagCompound payload = new NBTTagCompound();
        payload.setTag("icon", (icon != null ? icon : ItemStack.EMPTY).writeToNBT(new NBTTagCompound()));
        if(mainText != null) payload.setString("mainText", mainText);
        if(subText != null) payload.setString("subText", subText);
        if(sound != null) payload.setString("sound", sound);

        if(players != null)
        {
            PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, players);
        } else
        {
            PacketSender.INSTANCE.sendToAll(ID_NAME, payload);
        }
    }

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (message) -> {
            PacketTypeRegistry.INSTANCE.getClientEvents().notification(message);
        });
    }
}

package betterquesting.network.handlers;

import betterquesting.network.PacketTypeRegistry;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.EntityPlayer;
import betterquesting.network.PacketSender;

public class NetCacheSync
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:cache_sync");

    public static void sendSync(EntityPlayer player)
    {
        NBTTagCompound payload = new NBTTagCompound();
        payload.setTag("data", player.questCache.writeToNBT(new NBTTagCompound()));
        PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, player);
    }

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (message) -> {
            PacketTypeRegistry.INSTANCE.getClientQuestCache().readFromNBT(message.getCompoundTag("data"));
            PacketTypeRegistry.INSTANCE.databaseChanged();
        });
    }
}

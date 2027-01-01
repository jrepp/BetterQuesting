package betterquesting.network.handlers;

import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.EntityPlayer;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.storage.QuestSettings;

public class NetSettingSync
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:setting_sync");

    public static void registerHandler()
    {
        // Settings can not be edited over the network yet: the sender just gets the current ones back
        PacketTypeRegistry.INSTANCE.registerServerHandler(ID_NAME, (message, sender) -> sendSync(sender));
    }

    public static void sendSync(EntityPlayer player)
    {
        NBTTagCompound payload = new NBTTagCompound();
        payload.setTag("data", QuestSettings.INSTANCE.writeToNBT(new NBTTagCompound()));

        if(player != null)
        {
            PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, player);
        } else
        {
            PacketSender.INSTANCE.sendToAll(ID_NAME, payload);
        }
    }

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (message) -> {
            QuestSettings.INSTANCE.readFromNBT(message.getCompoundTag("data"));
            PacketTypeRegistry.INSTANCE.databaseChanged();
        });
    }
}

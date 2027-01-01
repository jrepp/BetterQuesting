package betterquesting.network.handlers;

import betterquesting.network.PacketTypeRegistry;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.EntityPlayer;
import betterquesting.network.PacketSender;
import betterquesting.storage.LifeDatabase;
import java.util.Arrays;
import java.util.UUID;

public class NetLifeSync
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:life_sync");

    public static void sendSync(EntityPlayer[] players, UUID[] playerIDs)
    {
        NBTTagCompound payload = new NBTTagCompound();
        payload.setTag("data", LifeDatabase.INSTANCE.writeToNBT(new NBTTagCompound(), playerIDs == null ? null : Arrays.asList(playerIDs)));
        payload.setBoolean("merge", playerIDs != null);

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
            LifeDatabase.INSTANCE.readFromNBT(message.getCompoundTag("data"), message.getBoolean("merge"));
            PacketTypeRegistry.INSTANCE.databaseChanged();
        });
    }
}

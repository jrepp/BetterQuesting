package betterquesting.network.handlers;

import betterquesting.questing.party.PartyManager;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.compat.EntityPlayer;
import betterquesting.network.PacketSender;
import betterquesting.api.api.QuestingAPI;
import betterquesting.questing.party.PartyInvitations;
import java.util.Collections;
import java.util.UUID;

public class NetInviteSync
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:invite_sync");

    // If I need to send other people's invites to players then I'll deal with that another time
    public static void sendSync(EntityPlayer player)
    {
        NBTTagCompound payload = new NBTTagCompound();
        UUID playerID = QuestingAPI.getQuestingUUID(player);
        payload.setInteger("action", 0);
        payload.setTag("data", PartyInvitations.INSTANCE.writeToNBT(new NBTTagList(), Collections.singletonList(playerID)));
        PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, player);
    }

    public static void sendRevoked(EntityPlayer player, int... IDs)
    {
        NBTTagCompound payload = new NBTTagCompound();
        payload.setInteger("action", 1);
        payload.setIntArray("IDs", IDs);
        PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, player);
    }

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (message) -> {
            int action = message.getInteger("action");
            UUID self = PacketTypeRegistry.INSTANCE.getClientPlayer();

            if(action == 0)
            {
                PartyInvitations.INSTANCE.readFromNBT(message.getTagList("data", 10), true);
                PacketTypeRegistry.INSTANCE.databaseChanged();
            } else if(action == 1 && self != null)
            {
                PartyInvitations.INSTANCE.revokeInvites(self, message.getIntArray("IDs"));
                PacketTypeRegistry.INSTANCE.databaseChanged();
            }
        });
    }
}

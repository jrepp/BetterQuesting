package betterquesting.network.handlers;

import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.EntityPlayer;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.api.api.QuestingAPI;
import betterquesting.api.questing.party.IParty;
import betterquesting.api2.storage.DBEntry;
import betterquesting.questing.party.PartyInvitations;
import betterquesting.questing.party.PartyManager;
import betterquesting.storage.NameCache;
import java.util.List;
import java.util.Map.Entry;
import java.util.UUID;

public class NetBulkSync // Clears local data and negotiates a full resync with the server
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:main_sync");

    public static void registerHandler()
    {
        PacketTypeRegistry.INSTANCE.registerServerHandler(ID_NAME, NetBulkSync::onServer);
    }

    public static void sendReset(EntityPlayer player, boolean reset, boolean respond)
    {
        NBTTagCompound payload = new NBTTagCompound();
        payload.setBoolean("reset", reset);
        payload.setBoolean("respond", respond);
        PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, player);
    }

    public static void sendSync(EntityPlayer player)
    {
        boolean nameChanged = NameCache.INSTANCE.updateName(player);
        UUID playerID = QuestingAPI.getQuestingUUID(player);

        NetSettingSync.sendSync(player);
        NetItemTable.sendSync(player); // Before the quests, so that their items can be shown
        NetQuestSync.sendSync(player, null, true, true);
        NetChapterSync.sendSync(player, null);
        NetLifeSync.sendSync(new EntityPlayer[]{player}, new UUID[]{playerID});
        DBEntry<IParty> party = PartyManager.INSTANCE.getParty(playerID);
        List<Entry<Integer,Long>> invites = PartyInvitations.INSTANCE.getPartyInvites(playerID);
        int partyCount = invites.size() + (party == null ? 0 : 1);

        if(partyCount > 0)
        {
            int[] pids = new int[partyCount];
            for(int i = 0; i < invites.size(); i++)
            {
                pids[i] = invites.get(i).getKey();
            }
            if(party != null) pids[partyCount - 1] = party.getID();

            NetPartySync.sendSync(new EntityPlayer[]{player}, pids);
        }

        if(party != null)
        {
            NetNameSync.quickSync(nameChanged ? null : player, party.getID());
        } else
        {
            NetNameSync.sendNames(new EntityPlayer[]{player}, new UUID[]{playerID}, null);
        }

        NetInviteSync.sendSync(player);
        NetCacheSync.sendSync(player);
    }

    private static void onServer(NBTTagCompound message, EntityPlayer sender)
    {
        // A full sync is costly, so a client gets at most one a second
        Integer last = sender.lastFullSync;
        if(last != null && sender.ticksExisted - last < 20) return;
        sender.lastFullSync = sender.ticksExisted;
        sendSync(sender); // Can include more sync options at a later date
    }

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (message) -> {
            if(message.getBoolean("reset")) PacketTypeRegistry.INSTANCE.resetClient();
            PacketTypeRegistry.INSTANCE.databaseChanged();

            // Asks for the data
            if(message.getBoolean("respond")) PacketSender.INSTANCE.sendToServer(ID_NAME, new NBTTagCompound());
        });
    }
}

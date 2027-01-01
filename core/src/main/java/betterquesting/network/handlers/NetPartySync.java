package betterquesting.network.handlers;

import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.MinecraftServer;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.api.questing.party.IParty;
import betterquesting.api2.storage.DBEntry;
import betterquesting.questing.party.PartyManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Ignore the invite system here. We'll deal wih that elsewhere
public class NetPartySync
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:party_sync");

    public static void registerHandler()
    {
        PacketTypeRegistry.INSTANCE.registerServerHandler(ID_NAME, NetPartySync::onServer);
    }

    public static void quickSync(int partyID)
    {
        MinecraftServer server = MinecraftServer.getInstance();
        IParty party = PartyManager.INSTANCE.getValue(partyID);

        if(server == null || party == null) return;

        List<EntityPlayer> players = new ArrayList<>();

        for(UUID uuid : party.getMembers())
        {
            EntityPlayer p = server.getPlayerByUUID(uuid);
            if(p != null) players.add(p);
        }

        sendSync(players.toArray(new EntityPlayer[0]), new int[]{partyID});
    }

    public static void sendSync(EntityPlayer[] players, int[] partyIDs)
    {
        if(partyIDs != null && partyIDs.length <= 0) return;
        if(players != null && players.length <= 0) return;

        NBTTagList dataList = new NBTTagList();
        final List<DBEntry<IParty>> partySubset = partyIDs == null ? PartyManager.INSTANCE.getEntries() : PartyManager.INSTANCE.bulkLookup(partyIDs);
        for(DBEntry<IParty> party : partySubset)
        {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("partyID", party.getID());
            entry.setTag("config", party.getValue().writeToNBT(new NBTTagCompound()));
            dataList.appendTag(entry);
        }

        NBTTagCompound payload = new NBTTagCompound();
        payload.setTag("data", dataList);
        payload.setBoolean("merge", partyIDs != null);

        if(players == null)
        {
            PacketSender.INSTANCE.sendToAll(ID_NAME, payload);
        } else
        {
            PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, players);
        }
    }

    private static void onServer(NBTTagCompound payload, EntityPlayer sender)
    {
        sendSync(new EntityPlayer[]{sender}, RequestIds.read(payload, "partyIDs"));
    }

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (message) -> {
            NBTTagList data = message.getTagList("data", 10);
            if(!message.getBoolean("merge")) PartyManager.INSTANCE.reset();

            for(int i = 0; i < data.tagCount(); i++)
            {
                NBTTagCompound tag = data.getCompoundTagAt(i);
                if(!tag.hasKey("partyID", 99)) continue;
                int partyID = tag.getInteger("partyID");

                IParty party = PartyManager.INSTANCE.getValue(partyID);
                if(party == null) party = PartyManager.INSTANCE.createNew(partyID);

                party.readFromNBT(tag.getCompoundTag("config"));
            }
            PacketTypeRegistry.INSTANCE.databaseChanged();
        });
    }
}

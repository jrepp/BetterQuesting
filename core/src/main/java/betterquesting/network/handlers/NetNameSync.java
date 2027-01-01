package betterquesting.network.handlers;

import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.MinecraftServer;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.api.questing.party.IParty;
import betterquesting.questing.party.PartyManager;
import betterquesting.storage.NameCache;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class NetNameSync
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:name_sync");
    private static final int REQUEST_LIMIT = 1000;

    public static void registerHandler()
    {
        PacketTypeRegistry.INSTANCE.registerServerHandler(ID_NAME, NetNameSync::onServer);
    }

    public static void quickSync(EntityPlayer player, int partyID)
    {
        IParty party = PartyManager.INSTANCE.getValue(partyID);
        if(party == null) return;

        NBTTagCompound payload = new NBTTagCompound();
        payload.setTag("data", NameCache.INSTANCE.writeToNBT(new NBTTagList(), party.getMembers()));
        payload.setBoolean("merge", true);

        if(player != null)
        {
            PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, player);
        } else
        {
            MinecraftServer server = MinecraftServer.getInstance();
            if(server == null) return;
            List<EntityPlayer> playerList = new ArrayList<>();

            for(UUID playerID : party.getMembers())
            {
                EntityPlayer p = server.getPlayerByUUID(playerID);
                if(p != null) playerList.add(p);
            }

            PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, playerList.toArray(new EntityPlayer[0]));
        }
    }

    public static void sendNames(EntityPlayer[] players, UUID[] uuids, String[] names)
    {
        List<UUID> idList = (uuids == null && names == null) ? null : new ArrayList<>();
        if(uuids != null) idList.addAll(Arrays.asList(uuids));
        if(names != null)
        {
            for(String s : names)
            {
                UUID id = NameCache.INSTANCE.getUUID(s);
                if(id != null) idList.add(id);
            }
        }

        NBTTagCompound payload = new NBTTagCompound();
        payload.setTag("data", NameCache.INSTANCE.writeToNBT(new NBTTagList(), idList));
        payload.setBoolean("merge", idList != null);

        if(players == null)
        {
            PacketSender.INSTANCE.sendToAll(ID_NAME, payload);
        } else
        {
            PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, players);
        }
    }

    private static void onServer(NBTTagCompound message, EntityPlayer sender)
    {
        UUID[] uuids = null;
        String[] names = null;

        if(message.hasKey("uuids", 9))
        {
            NBTTagList uList = message.getTagList("uuids", 8);
            List<UUID> found = new ArrayList<>();
            for(int i = 0; i < Math.min(uList.tagCount(), REQUEST_LIMIT); i++)
            {
                try
                {
                    found.add(UUID.fromString(uList.getStringTagAt(i)));
                } catch(IllegalArgumentException ignored){}
            }
            uuids = found.stream().distinct().toArray(UUID[]::new);
        }

        if(message.hasKey("names", 9))
        {
            NBTTagList uList = message.getTagList("names", 8);
            names = new String[Math.min(uList.tagCount(), REQUEST_LIMIT)];
            for(int i = 0; i < names.length; i++)
            {
                names[i] = uList.getStringTagAt(i);
            }
            names = Arrays.stream(names).distinct().toArray(String[]::new);
        }

        sendNames(new EntityPlayer[]{sender}, uuids, names);
    }

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (message) -> {
            NameCache.INSTANCE.readFromNBT(message.getTagList("data", 10), message.getBoolean("merge"));
            PacketTypeRegistry.INSTANCE.databaseChanged();
        });
    }
}

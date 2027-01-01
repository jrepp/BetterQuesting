package betterquesting.network.handlers;

import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.MinecraftServer;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.api.api.QuestingAPI;
import betterquesting.api.enums.EnumPartyStatus;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.party.IParty;
import betterquesting.api2.storage.DBEntry;
import betterquesting.compat.log.Level;
import betterquesting.core.BetterQuesting;
import betterquesting.network.PacketAssembly;
import betterquesting.questing.party.PartyInvitations;
import betterquesting.questing.party.PartyManager;
import betterquesting.storage.NameCache;
import java.io.IOException;
import java.util.UUID;

public class NetPartyAction
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("betterquesting:party_action");
    private static final int NAME_LIMIT = 64;

    public static void registerHandler()
    {
        PacketTypeRegistry.INSTANCE.registerServerHandler(ID_NAME, NetPartyAction::onServer);
    }

    private static void onServer(NBTTagCompound message, EntityPlayer sender)
    {
        int action = !message.hasKey("action", 99) ? -1 : message.getInteger("action");
        int partyID = !message.hasKey("partyID", 99) ? -1 : message.getInteger("partyID");
        IParty party = PartyManager.INSTANCE.getValue(partyID);
        int permission = party == null ? 0 : checkPermission(QuestingAPI.getQuestingUUID(sender), party);

        switch(action)
        {
            case 0:
                createParty(sender, message.getString("name"));
                break;
            case 1:
                if(permission < 3 || party == null) break;
                deleteParty(partyID);
                break;
            case 2:
                if(permission < 2 || party == null) break;
                editParty(partyID, party, message.getCompoundTag("data"));
                break;
            case 3:
                if(permission < 2 || party == null) break;
                inviteUser(partyID, message.getString("username"), message.getLong("expiry"));
                break;
            case 4:
                acceptInvite(partyID, sender); // Probably the only thing an OP can't force
                break;
            case 5:
                kickUser(partyID, sender, party, message.getString("username"), permission);
                break;
            default:
                BetterQuesting.logger.log(Level.WARN, "Invalid party action '" + action + "' from " + sender.getName());
        }
    }

    private static void createParty(EntityPlayer sender, String name)
    {
        UUID playerID = QuestingAPI.getQuestingUUID(sender);
        if(name.length() > NAME_LIMIT || PartyManager.INSTANCE.getParty(playerID) != null) return;
        int partyID = PartyManager.INSTANCE.nextID();
        IParty party = PartyManager.INSTANCE.createNew(partyID);
        party.getProperties().setProperty(NativeProps.NAME, name);
        party.setStatus(playerID, EnumPartyStatus.OWNER);
        NetPartySync.sendSync(new EntityPlayer[]{sender}, new int[]{partyID});
    }

    private static void deleteParty(int partyID)
    {
        PartyManager.INSTANCE.removeID(partyID);
        PartyInvitations.INSTANCE.purgeInvites(partyID);
        NBTTagCompound payload = new NBTTagCompound();
        payload.setInteger("action", 1);
        payload.setInteger("partyID", partyID);
        PacketSender.INSTANCE.sendToAll(ID_NAME, payload); // Invites need to be purged from everyone
    }

    private static void editParty(int partyID, IParty party, NBTTagCompound settings)
    {
        try // What is kept here is saved with the world, so it has to stay small
        {
            if(PacketAssembly.encode(settings).length > 4096) return;
        } catch(IOException e)
        {
            return;
        }
        party.readProperties(settings);
        NetPartySync.quickSync(partyID);
    }

    private static void inviteUser(int partyID, String username, long expiry)
    {
        UUID uuid = null;
        MinecraftServer server = MinecraftServer.getInstance();
        if(server == null) return;
        EntityPlayer player = server.getPlayerByUsername(username);
        if(player != null) uuid = QuestingAPI.getQuestingUUID(player);
        if(uuid == null) uuid = NameCache.INSTANCE.getUUID(username);

        if(uuid != null)
        {
            PartyInvitations.INSTANCE.postInvite(uuid, partyID, expiry);
            if(player != null)
            {
                NetPartySync.sendSync(new EntityPlayer[]{player}, new int[]{partyID});
                NetInviteSync.sendSync(player);
            }
        }
    }

    private static void acceptInvite(int partyID, EntityPlayer sender)
    {
        UUID playerID = QuestingAPI.getQuestingUUID(sender);
        DBEntry<IParty> party = PartyManager.INSTANCE.getParty(playerID);
        if(party != null) return;

        if(PartyInvitations.INSTANCE.acceptInvite(playerID, partyID))
        {
            NetPartySync.quickSync(partyID);
            NetNameSync.quickSync(sender, partyID);
        }

        NetInviteSync.sendSync(sender);
    }

    private static void kickUser(int partyID, EntityPlayer sender, IParty party, String username, int permission) // Is also the leave action (self kick if you will)
    {
        MinecraftServer server = MinecraftServer.getInstance();
        if(party == null || server == null) return;

        UUID uuid = null;
        EntityPlayer player = server.getPlayerByUsername(username);
        if(player != null) uuid = QuestingAPI.getQuestingUUID(player);
        if(uuid == null) uuid = NameCache.INSTANCE.getUUID(username);
        if(uuid == null) return; // No idea who this is

        if(uuid.equals(QuestingAPI.getQuestingUUID(sender)) || checkPermission(uuid, party) < permission) // For future reference, this is checking the target has a permission lower than the sender
        {
            // Even if the kick isn't confirmed we still need to tell the clients incase of desync
            if(party.getStatus(uuid) != null) party.kickUser(uuid);

            if(party.getMembers().size() > 0)
            {
                NetPartySync.quickSync(partyID);
                if(player != null)
                {
                    NBTTagCompound payload = new NBTTagCompound();
                    payload.setInteger("action", 5);
                    payload.setInteger("partyID", partyID);
                    PacketSender.INSTANCE.sendToPlayers(ID_NAME, payload, player);
                }
            } else // No more members. Delete the party
            {
                deleteParty(partyID);
            }
        }
    }

    private static int checkPermission(UUID playerID, IParty party)
    {
        MinecraftServer server = MinecraftServer.getInstance();
        EntityPlayer player = server == null ? null : server.getPlayerByUUID(playerID);
        if(player != null && player.isOp()) return 4; // Can kick owners or force invites without needing to be a member of the party

        EnumPartyStatus status = party.getStatus(playerID);
        if(status == null) return 0; // Only OPs can edit parties they aren't a member of

        switch(status)
        {
            case MEMBER:
                return 1;
            case ADMIN:
                return 2;
            case OWNER:
                return 3;
            default:
                return 0;
        }
    }

    public static void registerClientHandler()
    {
        PacketTypeRegistry.INSTANCE.registerClientHandler(ID_NAME, (message) -> {
            int action = !message.hasKey("action", 99) ? -1 : message.getInteger("action");
            int partyID = !message.hasKey("partyID", 99) ? -1 : message.getInteger("partyID");

            if(action == 1) // Delete
            {
                PartyManager.INSTANCE.removeID(partyID);
                PartyInvitations.INSTANCE.purgeInvites(partyID);
                PacketTypeRegistry.INSTANCE.databaseChanged();
            } else if(action == 5) // Kicked
            {
                IParty party = PartyManager.INSTANCE.getValue(partyID);
                UUID self = PacketTypeRegistry.INSTANCE.getClientPlayer();

                if(party != null && self != null)
                {
                    party.kickUser(self);
                    PacketTypeRegistry.INSTANCE.databaseChanged();
                }
            }
        });
    }

    public static void sendAction(NBTTagCompound payload)
    {
        PacketSender.INSTANCE.sendToServer(ID_NAME, payload);
    }
}

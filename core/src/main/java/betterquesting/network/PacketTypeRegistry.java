package betterquesting.network;

import bq_standard.network.handlers.NetLootClaim;
import java.util.function.Consumer;
import bq_standard.core.proxies.CommonProxy;
import betterquesting.handlers.SaveLoadHandler;
import betterquesting.api2.cache.QuestCache;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.log.Level;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.core.BetterQuesting;
import betterquesting.network.handlers.*;
import bq_standard.network.handlers.NetRewardChoice;
import bq_standard.network.handlers.NetTaskCheckbox;
import bq_standard.network.handlers.NetTaskInteract;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/** The handlers for what players send. */
public class PacketTypeRegistry
{
    public static final PacketTypeRegistry INSTANCE = new PacketTypeRegistry();

    private final Map<String, BiConsumer<NBTTagCompound, EntityPlayer>> serverHandlers = new HashMap<>();
    private final Map<String, Consumer<NBTTagCompound>> clientHandlers = new HashMap<>();
    private static final UUID SERVER = new UUID(0L, 0L);
    private volatile ClientEvents clientEvents = new ClientEvents() {};
    private volatile UUID clientPlayer;
    private final QuestCache clientQuestCache = new QuestCache();
    private boolean clientReady = false;
    private boolean serverReported = false;
    // So a bad client is reported once, not once a packet
    private final Map<UUID, Boolean> reported = new HashMap<>();

    public synchronized void init()
    {
        if(!serverHandlers.isEmpty()) return;

        NetQuestSync.registerHandler();
        NetEditRefusal.registerHandler();
        NetQuestAction.registerHandler();
        NetChapterSync.registerHandler();
        NetPartySync.registerHandler();
        NetPartyAction.registerHandler();
        NetNameSync.registerHandler();
        NetSettingSync.registerHandler();
        NetBulkSync.registerHandler();
        NetRewardChoice.registerHandler();
        NetTaskCheckbox.registerHandler();
        NetTaskInteract.registerHandler();
    }

    public void registerServerHandler(ResourceLocation idName, BiConsumer<NBTTagCompound, EntityPlayer> method)
    {
        if(serverHandlers.put(idName.toString(), method) != null)
        {
            throw new IllegalArgumentException("Cannot register dupliate packet handler: " + idName);
        }
    }

    /** One piece from a player, on the server thread. Nothing in it is trusted. Unknown ids are ignored. */
    public void receive(EntityPlayer player, byte[] frame)
    {
        try
        {
            NBTTagCompound message = PacketAssembly.FROM_CLIENTS.assemblePacket(player.getUniqueID(), PacketAssembly.decode(frame));
            if(message == null) return;

            BiConsumer<NBTTagCompound, EntityPlayer> handler = serverHandlers.get(message.getString("ID"));
            if(handler != null) handler.accept(message, player);
        } catch(IOException | RuntimeException e)
        {
            PacketAssembly.FROM_CLIENTS.forget(player.getUniqueID());

            if(reported.put(player.getUniqueID(), true) == null)
            {
                BetterQuesting.logger.log(Level.WARN, "Dropped an invalid packet from " + player.getName() + ": " + e.getClass().getSimpleName() + " " + e.getMessage());
            }
        }
    }

    public void forget(UUID player)
    {
        PacketAssembly.FROM_CLIENTS.forget(player);
        reported.remove(player);
    }

    // === The client side. A server never calls any of this, and none of it changes what a server does. ===

    /** Registers the handlers for everything a server sends. Safe to call again. */
    public synchronized void initClient()
    {
        if(clientReady) return;
        clientReady = true;

        new CommonProxy().registerExpansion(); // To understand the tasks and rewards that arrive
        NetBulkSync.registerClientHandler();
        NetQuestSync.registerClientHandler();
        NetChapterSync.registerClientHandler();
        NetPartySync.registerClientHandler();
        NetPartyAction.registerClientHandler();
        NetInviteSync.registerClientHandler();
        NetLifeSync.registerClientHandler();
        NetNameSync.registerClientHandler();
        NetSettingSync.registerClientHandler();
        NetCacheSync.registerClientHandler();
        NetNotices.registerClientHandler();
        NetItemTable.registerClientHandler();
        NetRewardChoice.registerClientHandler();
        NetLootClaim.registerClientHandler();
    }

    public synchronized void registerClientHandler(ResourceLocation idName, Consumer<NBTTagCompound> method)
    {
        if(clientHandlers.put(idName.toString(), method) != null)
        {
            throw new IllegalArgumentException("Cannot register dupliate packet handler: " + idName);
        }
    }

    public void setClientEvents(ClientEvents events) { clientEvents = events != null ? events : new ClientEvents() {}; }

    public ClientEvents getClientEvents() { return clientEvents; }

    public void databaseChanged() { clientEvents.databaseChanged(); }

    /** The id of the player this client is. Needed to apply kicks, revoked invites and reward choices. */
    public void setClientPlayer(UUID player) { clientPlayer = player; }

    public UUID getClientPlayer() { return clientPlayer; }

    /** Which quests this player sees, can do and has to be told about. */
    public QuestCache getClientQuestCache() { return clientQuestCache; }

    /** One piece from the server, on the client's game thread. */
    public synchronized void receiveFromServer(byte[] frame)
    {
        initClient();

        try
        {
            NBTTagCompound message = PacketAssembly.FROM_SERVER.assemblePacket(SERVER, PacketAssembly.decode(frame));
            if(message == null) return;

            Consumer<NBTTagCompound> handler = clientHandlers.get(message.getString("ID"));
            if(handler != null) handler.accept(message);
        } catch(IOException | RuntimeException e)
        {
            PacketAssembly.FROM_SERVER.forget(SERVER);

            if(!serverReported)
            {
                serverReported = true;
                BetterQuesting.logger.log(Level.WARN, "Dropped an invalid packet from the server: " + e.getClass().getSimpleName() + " " + e.getMessage());
            }
        }
    }

    /** Empties all databases and unfinished messages, for when the client disconnects. */
    public synchronized void resetClient()
    {
        SaveLoadHandler.INSTANCE.unloadDatabases();
        ItemTable.reset();
        clientQuestCache.readFromNBT(new NBTTagCompound());
        PacketAssembly.FROM_SERVER.forget(SERVER);
        serverReported = false;
    }
}

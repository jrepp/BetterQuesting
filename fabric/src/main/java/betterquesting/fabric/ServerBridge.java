package betterquesting.fabric;

import betterquesting.compat.EntityPlayer;
import betterquesting.compat.MinecraftServer;
import betterquesting.handlers.EventHandler;
import betterquesting.network.PacketTypeRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** The running server as the rules see it. */
public class ServerBridge extends MinecraftServer
{
    public final net.minecraft.server.MinecraftServer server;
    private final Map<UUID, FabricPlayer> players = new HashMap<>();

    ServerBridge(net.minecraft.server.MinecraftServer server)
    {
        this.server = server;
    }

    public static ServerBridge get()
    {
        return MinecraftServer.getInstance() instanceof ServerBridge bridge ? bridge : null;
    }

    /** One stand-in per player id, kept through respawns, so that its quest cache is kept too. */
    public FabricPlayer wrap(ServerPlayer player)
    {
        FabricPlayer wrapper = players.computeIfAbsent(player.getUUID(), (id) -> new FabricPlayer(player));
        wrapper.player = player;
        return wrapper;
    }

    @Override
    public List<EntityPlayer> getPlayers()
    {
        List<EntityPlayer> list = new ArrayList<>();
        for(ServerPlayer player : server.getPlayerList().getPlayers()) list.add(wrap(player));
        return list;
    }

    void forget(UUID uuid)
    {
        players.remove(uuid);
        PacketTypeRegistry.INSTANCE.forget(uuid);
    }

    public void tick()
    {
        for(ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers()))
        {
            FabricPlayer wrapper = wrap(player);
            wrapper.ticksExisted++;

            // The original listened to the inventory screen. Comparing each tick finds the same changes
            if(inventoryChanged(wrapper)) bq_standard.handlers.EventHandler.INSTANCE.onInventoryChange(wrapper);

            EventHandler.INSTANCE.onPlayerTick(wrapper);
            bq_standard.handlers.EventHandler.INSTANCE.onPlayerTick(wrapper);
        }

        EventHandler.INSTANCE.onServerTick();
    }

    private static boolean inventoryChanged(FabricPlayer wrapper)
    {
        var inventory = wrapper.player.getInventory();
        int size = inventory.getContainerSize();
        boolean changed = wrapper.lastInventory == null;
        if(changed) wrapper.lastInventory = new ItemStack[size];

        for(int i = 0; i < size; i++)
        {
            ItemStack now = inventory.getItem(i);

            if(wrapper.lastInventory[i] == null || !ItemStack.matches(wrapper.lastInventory[i], now))
            {
                wrapper.lastInventory[i] = now.copy();
                changed = true;
            }
        }

        return changed;
    }
}

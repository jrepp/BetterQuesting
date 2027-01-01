package betterquesting.compat;

import java.util.List;
import java.util.UUID;

/** The stand-in for the server: its online players. */
public abstract class MinecraftServer
{
    private static volatile MinecraftServer current;

    /** Null when no server is running. */
    public static MinecraftServer getInstance() { return current; }

    public static void setInstance(MinecraftServer server) { current = server; }

    public abstract List<EntityPlayer> getPlayers();

    public EntityPlayer getPlayerByUUID(UUID uuid)
    {
        for(EntityPlayer player : getPlayers())
        {
            if(player.getUniqueID().equals(uuid)) return player;
        }
        return null;
    }

    public EntityPlayer getPlayerByUsername(String name)
    {
        for(EntityPlayer player : getPlayers())
        {
            if(player.getName().equalsIgnoreCase(name)) return player;
        }
        return null;
    }
}

package betterquesting.network;

import java.util.function.Consumer;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.MinecraftServer;
import betterquesting.compat.log.Level;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.core.BetterQuesting;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** Sends a named payload to players, split and encoded. The server module says how bytes reach a player. */
public class PacketSender
{
    public static final PacketSender INSTANCE = new PacketSender();

    private volatile BiConsumer<EntityPlayer, byte[]> transport;

    public void setTransport(BiConsumer<EntityPlayer, byte[]> transport)
    {
        this.transport = transport;
    }

    private volatile Consumer<byte[]> clientTransport;

    /** How a client's bytes reach the server. A server never sets this. */
    public void setClientTransport(Consumer<byte[]> transport)
    {
        this.clientTransport = transport;
    }

    public void sendToServer(ResourceLocation id, NBTTagCompound payload)
    {
        Consumer<byte[]> out = clientTransport;
        if(out != null) frames(id, payload).forEach(out);
    }

    public void sendToPlayers(ResourceLocation id, NBTTagCompound payload, EntityPlayer... players)
    {
        BiConsumer<EntityPlayer, byte[]> out = transport;
        if(out == null || players.length <= 0) return;

        for(byte[] frame : frames(id, payload))
        {
            for(EntityPlayer p : players) out.accept(p, frame);
        }
    }

    public void sendToAll(ResourceLocation id, NBTTagCompound payload)
    {
        MinecraftServer server = MinecraftServer.getInstance();
        if(server != null) sendToPlayers(id, payload, server.getPlayers().toArray(new EntityPlayer[0]));
    }

    private static List<byte[]> frames(ResourceLocation id, NBTTagCompound payload)
    {
        payload.setString("ID", id.toString());
        List<byte[]> frames = new ArrayList<>();

        try
        {
            for(NBTTagCompound part : PacketAssembly.splitPacket(payload)) frames.add(PacketAssembly.encode(part));
        } catch(IOException e)
        {
            BetterQuesting.logger.log(Level.ERROR, "Unable to encode a " + id + " packet", e);
            frames.clear();
        }

        return frames;
    }
}

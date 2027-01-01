package betterquesting.network;

import betterquesting.compat.nbt.CompressedStreamTools;
import betterquesting.compat.nbt.NBTTagCompound;

import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Splits large messages into pieces and joins them again, in the format of the original: the gzip compressed NBT cut
 * into {size, index, end, data} compounds. A client and a server can both use it. Each sender has at most one message
 * being joined, pieces have to arrive in order, and sizes are limited.
 */
public class PacketAssembly
{
    public static final int BUFFER_SIZE = 20480;
    /** Limits for what a client may send. */
    public static final PacketAssembly FROM_CLIENTS = new PacketAssembly(256 * 1024, 2 * 1024 * 1024);
    /** Limits for what a server may send. A large quest book is several megabytes of NBT. */
    public static final PacketAssembly FROM_SERVER = new PacketAssembly(32 * 1024 * 1024, 256L * 1024 * 1024);

    private static final class Buffer
    {
        final byte[] data;
        int received;

        Buffer(int size) { data = new byte[size]; }
    }

    private final int maxCompressed;
    private final long maxNbt;
    private final Map<UUID, Buffer> buffers = new ConcurrentHashMap<>();

    public PacketAssembly(int maxCompressed, long maxNbt)
    {
        this.maxCompressed = maxCompressed;
        this.maxNbt = maxNbt;
    }

    public static List<NBTTagCompound> splitPacket(NBTTagCompound tags) throws IOException
    {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        CompressedStreamTools.writeCompressed(tags, bytes);
        byte[] data = bytes.toByteArray();
        List<NBTTagCompound> parts = new ArrayList<>();

        for(int offset = 0; offset < data.length; offset += BUFFER_SIZE)
        {
            NBTTagCompound container = new NBTTagCompound();
            container.setInteger("size", data.length);
            container.setInteger("index", offset);
            container.setBoolean("end", offset + BUFFER_SIZE >= data.length);
            container.setByteArray("data", Arrays.copyOfRange(data, offset, Math.min(offset + BUFFER_SIZE, data.length)));
            parts.add(container);
        }

        return parts;
    }

    /** One piece as the bytes put on the wire. */
    public static byte[] encode(NBTTagCompound fragment) throws IOException
    {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try(DataOutputStream out = new DataOutputStream(bytes))
        {
            CompressedStreamTools.write(fragment, out);
        }
        return bytes.toByteArray();
    }

    public static NBTTagCompound decode(byte[] frame) throws IOException
    {
        if(frame.length > BUFFER_SIZE + 1024) throw new IOException("Fragment is too large");
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(frame));
        NBTTagCompound tag = CompressedStreamTools.read(in, 4L * BUFFER_SIZE);
        if(in.available() > 0) throw new IOException("Extra bytes after a fragment");
        return tag;
    }

    /**
     * Adds one piece.
     *
     * @return the whole message, or null while more is expected
     * @throws IOException if the piece is not valid. The message it belonged to is dropped.
     */
    public NBTTagCompound assemblePacket(UUID owner, NBTTagCompound tags) throws IOException
    {
        int size = tags.getInteger("size");
        int index = tags.getInteger("index");
        boolean end = tags.getBoolean("end");
        byte[] data = tags.getByteArray("data");
        Buffer buffer = buffers.remove(owner);

        if(size <= 0 || size > maxCompressed || data.length == 0 || data.length > BUFFER_SIZE) throw new IOException("Invalid fragment size");

        if(index == 0) // A new message replaces an unfinished one
        {
            buffer = new Buffer(size);
        } else if(buffer == null || buffer.data.length != size || buffer.received != index)
        {
            throw new IOException("Fragment out of order");
        }

        if(data.length > size - index) throw new IOException("Fragment overruns its message");

        System.arraycopy(data, 0, buffer.data, index, data.length);
        buffer.received += data.length;

        if(!end)
        {
            if(buffer.received >= size) throw new IOException("Message is full but not ended");
            buffers.put(owner, buffer);
            return null;
        }

        if(buffer.received != size) throw new IOException("Message ended early");

        return CompressedStreamTools.readCompressed(buffer.data, maxNbt);
    }

    /** Drops what is unfinished for this sender. */
    public void forget(UUID owner)
    {
        buffers.remove(owner);
    }

    public int openCount()
    {
        return buffers.size();
    }
}

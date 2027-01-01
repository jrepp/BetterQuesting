package betterquesting.compat.nbt;

import java.io.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * The binary NBT format of Minecraft 1.12, used by the network payloads. Reading is limited in bytes and depth, as the
 * data may come from a hostile client.
 */
public final class CompressedStreamTools
{
    private static final int MAX_DEPTH = 64;

    public static void write(NBTTagCompound tag, DataOutput out) throws IOException
    {
        out.writeByte(10);
        out.writeUTF("");
        writePayload(tag, out);
    }

    public static void writeCompressed(NBTTagCompound tag, OutputStream out) throws IOException
    {
        try(DataOutputStream data = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(out))))
        {
            write(tag, data);
        }
    }

    /** @param limit the most bytes of memory the result may claim */
    public static NBTTagCompound read(DataInput in, long limit) throws IOException
    {
        if(in.readByte() != 10) throw new IOException("Root tag must be a compound");
        in.readUTF();
        return (NBTTagCompound)readPayload((byte)10, in, new long[]{limit}, 0);
    }

    public static NBTTagCompound readCompressed(byte[] data, long limit) throws IOException
    {
        try(DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(new ByteArrayInputStream(data)))))
        {
            return read(in, limit);
        }
    }

    private static void writePayload(NBTBase tag, DataOutput out) throws IOException
    {
        switch(tag.getId())
        {
            case 1: out.writeByte(((NBTPrimitive)tag).getByte()); break;
            case 2: out.writeShort(((NBTPrimitive)tag).getShort()); break;
            case 3: out.writeInt(((NBTPrimitive)tag).getInt()); break;
            case 4: out.writeLong(((NBTPrimitive)tag).getLong()); break;
            case 5: out.writeFloat(((NBTPrimitive)tag).getFloat()); break;
            case 6: out.writeDouble(((NBTPrimitive)tag).getDouble()); break;
            case 7:
                byte[] bytes = ((NBTTagByteArray)tag).getByteArray();
                out.writeInt(bytes.length);
                out.write(bytes);
                break;
            case 8: out.writeUTF(((NBTTagString)tag).getString()); break;
            case 9:
                NBTTagList list = (NBTTagList)tag;
                out.writeByte(list.getTagType());
                out.writeInt(list.tagCount());
                for(NBTBase entry : list) writePayload(entry, out);
                break;
            case 10:
                NBTTagCompound compound = (NBTTagCompound)tag;
                for(String key : compound.getKeySet())
                {
                    NBTBase value = compound.getTag(key);
                    out.writeByte(value.getId());
                    out.writeUTF(key);
                    writePayload(value, out);
                }
                out.writeByte(0);
                break;
            case 11:
                int[] ints = ((NBTTagIntArray)tag).getIntArray();
                out.writeInt(ints.length);
                for(int i : ints) out.writeInt(i);
                break;
            case 12:
                NBTTagLongArray longs = (NBTTagLongArray)tag;
                String text = longs.toString();
                String[] parts = text.substring(3, text.length() - 1).split(",");
                int n = text.length() <= 4 ? 0 : parts.length;
                out.writeInt(n);
                for(int i = 0; i < n; i++) out.writeLong(Long.parseLong(parts[i].substring(0, parts[i].length() - 1)));
                break;
            default:
                throw new IOException("Unknown tag type");
        }
    }

    private static void claim(long[] left, long bytes) throws IOException
    {
        left[0] -= bytes;
        if(bytes < 0 || left[0] < 0) throw new IOException("NBT data is too large");
    }

    private static int length(DataInput in, long[] left, int size) throws IOException
    {
        int n = in.readInt();
        if(n < 0) throw new IOException("Negative length");
        claim(left, (long)n * size);
        return n;
    }

    private static NBTBase readPayload(byte id, DataInput in, long[] left, int depth) throws IOException
    {
        if(depth > MAX_DEPTH) throw new IOException("NBT data is nested too deeply");
        claim(left, 16);

        switch(id)
        {
            case 1: return new NBTTagByte(in.readByte());
            case 2: return new NBTTagShort(in.readShort());
            case 3: return new NBTTagInt(in.readInt());
            case 4: return new NBTTagLong(in.readLong());
            case 5: return new NBTTagFloat(in.readFloat());
            case 6: return new NBTTagDouble(in.readDouble());
            case 7:
                byte[] bytes = new byte[length(in, left, 1)];
                in.readFully(bytes);
                return new NBTTagByteArray(bytes);
            case 8:
                String s = in.readUTF();
                claim(left, s.length() * 2L);
                return new NBTTagString(s);
            case 9:
                byte type = in.readByte();
                int count = length(in, left, 4);
                if(type == 0 && count > 0) throw new IOException("List without a type");
                NBTTagList list = new NBTTagList();
                for(int i = 0; i < count; i++) list.appendTag(readPayload(type, in, left, depth + 1));
                return list;
            case 10:
                NBTTagCompound compound = new NBTTagCompound();
                byte next;
                while((next = in.readByte()) != 0)
                {
                    String key = in.readUTF();
                    claim(left, 32 + key.length() * 2L);
                    compound.setTag(key, readPayload(next, in, left, depth + 1));
                }
                return compound;
            case 11:
                int[] ints = new int[length(in, left, 4)];
                for(int i = 0; i < ints.length; i++) ints[i] = in.readInt();
                return new NBTTagIntArray(ints);
            case 12:
                long[] longs = new long[length(in, left, 8)];
                for(int i = 0; i < longs.length; i++) longs[i] = in.readLong();
                return new NBTTagLongArray(longs);
            default:
                throw new IOException("Unknown tag type");
        }
    }
}

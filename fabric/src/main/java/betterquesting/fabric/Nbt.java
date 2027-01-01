package betterquesting.fabric;

import betterquesting.compat.nbt.CompressedStreamTools;
import betterquesting.compat.nbt.NBTTagCompound;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

import java.io.*;

/** Between the ported NBT classes and Minecraft's, through the binary format both read. */
final class Nbt
{
    static CompoundTag toMinecraft(NBTTagCompound tag)
    {
        if(tag == null) return null;

        try
        {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            CompressedStreamTools.write(tag, new DataOutputStream(bytes));
            return NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())), NbtAccounter.unlimitedHeap());
        } catch(IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    static NBTTagCompound toCompat(CompoundTag tag)
    {
        if(tag == null) return null;

        try
        {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            NbtIo.write(tag, (DataOutput)new DataOutputStream(bytes));
            return CompressedStreamTools.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())), Long.MAX_VALUE);
        } catch(IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }
}

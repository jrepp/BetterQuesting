package betterquesting.compat.nbt;

/** Numeric tags. Conversions between widths behave as in Minecraft 1.12 (floating point values are floored). */
public abstract class NBTPrimitive extends NBTBase
{
    public abstract long getLong();

    public abstract int getInt();

    public abstract short getShort();

    public abstract byte getByte();

    public abstract double getDouble();

    public abstract float getFloat();

    static int floor(double value)
    {
        int i = (int)value;
        return value < (double)i ? i - 1 : i;
    }
}

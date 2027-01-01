package betterquesting.compat.mc;

import betterquesting.compat.nbt.NBTTagCompound;

/** The saved form of a Forge fluid stack. The fluid is a name only and is never looked up. */
public class FluidStack
{
    private final String fluidName;
    public int amount;
    public NBTTagCompound tag;

    public FluidStack(String fluidName, int amount)
    {
        this.fluidName = fluidName;
        this.amount = amount;
    }

    public String getFluidName() { return fluidName; }

    public NBTTagCompound writeToNBT(NBTTagCompound nbt)
    {
        nbt.setString("FluidName", fluidName);
        nbt.setInteger("Amount", amount);
        if(tag != null) nbt.setTag("Tag", tag);
        return nbt;
    }

    public FluidStack copy()
    {
        FluidStack stack = new FluidStack(fluidName, amount);
        stack.tag = tag == null ? null : tag.copy();
        return stack;
    }
}

package betterquesting.api.properties.basic;

import betterquesting.compat.nbt.NBTBase;
import betterquesting.compat.nbt.NBTPrimitive;
import betterquesting.compat.nbt.NBTTagByte;
import betterquesting.compat.mc.ResourceLocation;

public class PropertyTypeByte extends PropertyTypeBase<Byte>
{
	public PropertyTypeByte(ResourceLocation key, Byte def)
	{
		super(key, def);
	}

	@Override
	public Byte readValue(NBTBase nbt)
	{
		if(nbt == null || !(nbt instanceof NBTPrimitive))
		{
			return this.getDefault();
		}
		
		return ((NBTPrimitive)nbt).getByte();
	}

	@Override
	public NBTBase writeValue(Byte value)
	{
		if(value == null)
		{
			return new NBTTagByte(this.getDefault());
		}
		
		return new NBTTagByte(value);
	}
}

package betterquesting.api.properties.basic;

import betterquesting.compat.nbt.NBTBase;
import betterquesting.compat.nbt.NBTPrimitive;
import betterquesting.compat.nbt.NBTTagLong;
import betterquesting.compat.mc.ResourceLocation;

public class PropertyTypeLong extends PropertyTypeBase<Long>
{
	public PropertyTypeLong(ResourceLocation key, Long def)
	{
		super(key, def);
	}

	@Override
	public Long readValue(NBTBase nbt)
	{
		if(nbt == null || !(nbt instanceof NBTPrimitive))
		{
			return this.getDefault();
		}
		
		return ((NBTPrimitive)nbt).getLong();
	}

	@Override
	public NBTBase writeValue(Long value)
	{
		if(value == null)
		{
			return new NBTTagLong(this.getDefault());
		}
		
		return new NBTTagLong(value);
	}
}

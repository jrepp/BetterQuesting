package betterquesting.api.properties.basic;

import betterquesting.compat.nbt.NBTBase;
import betterquesting.compat.nbt.NBTPrimitive;
import betterquesting.compat.nbt.NBTTagInt;
import betterquesting.compat.mc.ResourceLocation;

public class PropertyTypeInteger extends PropertyTypeBase<Integer>
{
	public PropertyTypeInteger(ResourceLocation key, Integer def)
	{
		super(key, def);
	}

	@Override
	public Integer readValue(NBTBase nbt)
	{
		if(nbt == null || !(nbt instanceof NBTPrimitive))
		{
			return this.getDefault();
		}
		
		return ((NBTPrimitive)nbt).getInt();
	}

	@Override
	public NBTBase writeValue(Integer value)
	{
		if(value == null)
		{
			return new NBTTagInt(this.getDefault());
		}
		
		return new NBTTagInt(value);
	}
}

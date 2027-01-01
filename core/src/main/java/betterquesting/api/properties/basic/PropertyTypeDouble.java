package betterquesting.api.properties.basic;

import betterquesting.compat.nbt.NBTBase;
import betterquesting.compat.nbt.NBTPrimitive;
import betterquesting.compat.nbt.NBTTagDouble;
import betterquesting.compat.mc.ResourceLocation;

public class PropertyTypeDouble extends PropertyTypeBase<Double>
{
	public PropertyTypeDouble(ResourceLocation key, Double def)
	{
		super(key, def);
	}

	@Override
	public Double readValue(NBTBase nbt)
	{
		if(nbt == null || !(nbt instanceof NBTPrimitive))
		{
			return this.getDefault();
		}
		
		return ((NBTPrimitive)nbt).getDouble();
	}

	@Override
	public NBTBase writeValue(Double value)
	{
		if(value == null)
		{
			return new NBTTagDouble(this.getDefault());
		}
		
		return new NBTTagDouble(value);
	}
}

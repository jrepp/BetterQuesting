package betterquesting.api.properties.basic;

import betterquesting.compat.nbt.NBTBase;
import betterquesting.compat.nbt.NBTPrimitive;
import betterquesting.compat.nbt.NBTTagFloat;
import betterquesting.compat.mc.ResourceLocation;

public class PropertyTypeFloat extends PropertyTypeBase<Float>
{
	public PropertyTypeFloat(ResourceLocation key, Float def)
	{
		super(key, def);
	}

	@Override
	public Float readValue(NBTBase nbt)
	{
		if(nbt == null || !(nbt instanceof NBTPrimitive))
		{
			return this.getDefault();
		}
		
		return ((NBTPrimitive)nbt).getFloat();
	}

	@Override
	public NBTBase writeValue(Float value)
	{
		if(value == null)
		{
			return new NBTTagFloat(this.getDefault());
		}
		
		return new NBTTagFloat(value);
	}
}

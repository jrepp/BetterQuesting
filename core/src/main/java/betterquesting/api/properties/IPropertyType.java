package betterquesting.api.properties;

import betterquesting.compat.nbt.NBTBase;
import betterquesting.compat.mc.ResourceLocation;

public interface IPropertyType<T>
{
	ResourceLocation getKey();
	T getDefault();
	
	T readValue(NBTBase nbt);
	NBTBase writeValue(T value);
}

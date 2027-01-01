package betterquesting.api.properties.basic;

import betterquesting.compat.nbt.NBTBase;
import betterquesting.compat.nbt.NBTTagString;
import betterquesting.compat.mc.ResourceLocation;

public class PropertyTypeEnum<E extends Enum<E>> extends PropertyTypeBase<E>
{
	private final Class<E> eClazz;
	
	public PropertyTypeEnum(ResourceLocation key, E def)
	{
		super(key, def);
		
		eClazz = def.getDeclaringClass();
	}
	
	@Override
	public E readValue(NBTBase nbt)
	{
		if(nbt == null || nbt.getId() != 8)
		{
			return this.getDefault();
		}
		
		try
		{
			return Enum.valueOf(eClazz, ((NBTTagString)nbt).getString());
		} catch(Exception e)
		{
			return this.getDefault();
		}
	}
	
	@Override
	public NBTBase writeValue(E value)
	{
		if(value == null)
		{
			return new NBTTagString(this.getDefault().toString());
		}
		
		return new NBTTagString(value.toString());
	}
}

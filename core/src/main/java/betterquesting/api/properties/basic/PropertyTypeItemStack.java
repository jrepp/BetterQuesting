package betterquesting.api.properties.basic;

import betterquesting.compat.nbt.NBTBase;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.api.utils.BigItemStack;
import betterquesting.api.utils.JsonHelper;

public class PropertyTypeItemStack extends PropertyTypeBase<BigItemStack>
{
	public PropertyTypeItemStack(ResourceLocation key, BigItemStack def)
	{
		super(key, def);
	}
	
	@Override
	public BigItemStack readValue(NBTBase nbt)
	{
		if(nbt == null || nbt.getId() != 10)
		{
			return this.getDefault();
		}
		
		return JsonHelper.JsonToItemStack((NBTTagCompound)nbt);
	}
	
	@Override
	public NBTBase writeValue(BigItemStack value)
	{
		NBTTagCompound nbt = new NBTTagCompound();
		
		if(value == null || value.getBaseStack() == null)
		{
			getDefault().writeToNBT(nbt);
		} else
		{
			value.writeToNBT(nbt);
		}
		
		return nbt;
	}
}

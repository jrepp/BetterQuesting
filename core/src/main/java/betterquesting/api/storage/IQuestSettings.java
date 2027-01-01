package betterquesting.api.storage;

import betterquesting.api.properties.IPropertyContainer;
import betterquesting.compat.EntityPlayer;


public interface IQuestSettings extends IPropertyContainer
{
	boolean canUserEdit(EntityPlayer player);
    void reset();
}

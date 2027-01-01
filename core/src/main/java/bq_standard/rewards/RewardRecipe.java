package bq_standard.rewards;

import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.rewards.IReward;
import betterquesting.api2.storage.DBEntry;
import bq_standard.rewards.factory.FactoryRewardRecipe;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.mc.ResourceLocation;


public class RewardRecipe implements IReward
{
    public String recipeNames = "minecraft:crafting_table\nminecraft:chest";
    
    @Override
    public String getUnlocalisedName()
    {
        return "bq_standard.reward.recipe";
    }
    
    @Override
    public ResourceLocation getFactoryID()
    {
        return FactoryRewardRecipe.INSTANCE.getRegistryName();
    }
    
    @Override
    public boolean canClaim(EntityPlayer player, DBEntry<IQuest> quest)
    {
        return true;
    }
    
    @Override
    public void claimReward(EntityPlayer player, DBEntry<IQuest> quest)
    {
        player.unlockRecipes(recipeNames.split("\n"));
    }
    
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt)
    {
        nbt.setString("recipes", recipeNames);
        return nbt;
    }
    
    @Override
    public void readFromNBT(NBTTagCompound nbt)
    {
        recipeNames = nbt.getString("recipes");
    }
}

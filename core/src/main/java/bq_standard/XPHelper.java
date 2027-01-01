package bq_standard;

import betterquesting.compat.EntityPlayer;

public class XPHelper
{
	// Pre-calculated XP levels at 1M intervals for speed searching
	private static long[] QUICK_XP = new long[2147];
	
	static
	{
		for(int i = 0; i < QUICK_XP.length; i++)
		{
			QUICK_XP[i] = getLevelXP(i * 1000000);
		}
	}
	
	public static void addXP(EntityPlayer player, long xp)
	{
		long experience = getPlayerXP(player) + xp;
		int total = experience >= Integer.MAX_VALUE? Integer.MAX_VALUE : (int)experience;
		int level = getXPLevel(experience);
		long expForLevel = getLevelXP(level);
		float progress = (float)((double)(experience - expForLevel) / (double)xpBarCap(level));
		player.setExperience(total, level, Math.max(0F, progress)); // Sanity check
	}
	
	public static long getPlayerXP(EntityPlayer player)
	{
	    // Math.max is used here because for some reason the player.experience float value can sometimes be negitive in error
		return getLevelXP(player.getExperienceLevel()) + (long)(xpBarCap(player.getExperienceLevel()) * Math.max(0D, player.getExperience()));
	}
	
	public static long xpBarCap(int experienceLevel)
	{
		if(experienceLevel < 16)
		{
			return (long)(2D * experienceLevel + 7L);
		} else if(experienceLevel < 31)
		{
			return (long)(5D * experienceLevel - 38L);
		} else
		{
			return (long)(9D * experienceLevel - 158L);
		}
	}
	
	public static int getXPLevel(long xp)
	{
		if(xp <= 0) return 0;
		
		int i = 0;
		
		while(i < QUICK_XP.length && QUICK_XP[i] <= xp) i++;
		
		if(i > 0) i = (i - 1) * 1000000;
		
		while (i < Integer.MAX_VALUE && getLevelXP(i) <= xp) i++;
		
		return i - 1;
	}
	
	public static long getLevelXP(int level)
	{
		if(level <= 0) return 0;
		
		if(level < 17)
		{
			return (long)(Math.pow(level, 2D) + (level * 6D));
		} else if(level < 32)
		{
			return (long)(2.5D * Math.pow(level, 2D) - (level * 40.5D) + 360L);
		} else
		{
			return (long)(4.5D * Math.pow(level, 2D) - (level * 162.5D) + 2220L);
		}
	}
}

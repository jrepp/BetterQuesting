package bq_standard.core.proxies;

import betterquesting.api2.registry.IFactoryData;
import betterquesting.api2.registry.IRegistry;
import betterquesting.api.questing.rewards.IReward;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.questing.rewards.RewardRegistry;
import betterquesting.questing.tasks.TaskRegistry;
import bq_standard.rewards.factory.FactoryRewardChoice;
import bq_standard.rewards.factory.FactoryRewardCommand;
import bq_standard.rewards.factory.FactoryRewardItem;
import bq_standard.rewards.factory.FactoryRewardRecipe;
import bq_standard.rewards.factory.FactoryRewardScoreboard;
import bq_standard.rewards.factory.FactoryRewardXP;
import bq_standard.tasks.factory.FactoryTaskAdvancement;
import bq_standard.tasks.factory.FactoryTaskBlockBreak;
import bq_standard.tasks.factory.FactoryTaskCheckbox;
import bq_standard.tasks.factory.FactoryTaskCrafting;
import bq_standard.tasks.factory.FactoryTaskFluid;
import bq_standard.tasks.factory.FactoryTaskHunt;
import bq_standard.tasks.factory.FactoryTaskInteractEntity;
import bq_standard.tasks.factory.FactoryTaskInteractItem;
import bq_standard.tasks.factory.FactoryTaskLocation;
import bq_standard.tasks.factory.FactoryTaskMeeting;
import bq_standard.tasks.factory.FactoryTaskRetrieval;
import bq_standard.tasks.factory.FactoryTaskScoreboard;
import bq_standard.tasks.factory.FactoryTaskTame;
import bq_standard.tasks.factory.FactoryTaskTrigger;
import bq_standard.tasks.factory.FactoryTaskXP;

/** The type registration of the expansion. Events, network and GUI registration are not ported. */
public class CommonProxy
{
    // Once per JVM: the server side and the client side both ask for it
    private static boolean registered = false;

    public void registerExpansion()
    {
        synchronized(CommonProxy.class)
        {
            if(registered) return;
            registered = true;
            register();
        }
    }

    private static void register()
    {

        IRegistry<IFactoryData<ITask, NBTTagCompound>, ITask> taskReg = TaskRegistry.INSTANCE;
        taskReg.register(FactoryTaskBlockBreak.INSTANCE);
        taskReg.register(FactoryTaskCheckbox.INSTANCE);
        taskReg.register(FactoryTaskCrafting.INSTANCE);
        taskReg.register(FactoryTaskFluid.INSTANCE);
        taskReg.register(FactoryTaskHunt.INSTANCE);
        taskReg.register(FactoryTaskLocation.INSTANCE);
        taskReg.register(FactoryTaskMeeting.INSTANCE);
        taskReg.register(FactoryTaskRetrieval.INSTANCE);
        taskReg.register(FactoryTaskScoreboard.INSTANCE);
        taskReg.register(FactoryTaskXP.INSTANCE);
        taskReg.register(FactoryTaskAdvancement.INSTANCE);
        taskReg.register(FactoryTaskTame.INSTANCE);
        taskReg.register(FactoryTaskInteractItem.INSTANCE);
        taskReg.register(FactoryTaskInteractEntity.INSTANCE);
        taskReg.register(FactoryTaskTrigger.INSTANCE);

        IRegistry<IFactoryData<IReward, NBTTagCompound>, IReward> rewardReg = RewardRegistry.INSTANCE;
        rewardReg.register(FactoryRewardChoice.INSTANCE);
        rewardReg.register(FactoryRewardCommand.INSTANCE);
        rewardReg.register(FactoryRewardItem.INSTANCE);
        rewardReg.register(FactoryRewardScoreboard.INSTANCE);
        rewardReg.register(FactoryRewardXP.INSTANCE);
        rewardReg.register(FactoryRewardRecipe.INSTANCE);
    }
}

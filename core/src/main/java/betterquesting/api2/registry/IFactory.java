package betterquesting.api2.registry;

import betterquesting.compat.mc.ResourceLocation;

@Deprecated // Stop... just use lambdas
public interface IFactory<T>
{
    ResourceLocation getRegistryName();
    T createNew();
}

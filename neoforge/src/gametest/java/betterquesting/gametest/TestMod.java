package betterquesting.gametest;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

@Mod("betterquesting_gametest")
public class TestMod
{
    public TestMod(IEventBus bus)
    {
        bus.addListener((RegisterGameTestsEvent event) -> event.register(QuestGameTests.class));
    }
}

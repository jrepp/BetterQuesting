package betterquesting.network.handlers;

import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.EntityPlayer;
import betterquesting.network.PacketTypeRegistry;
import betterquesting.compat.log.Level;
import betterquesting.core.BetterQuesting;

/** The editors are not ported yet, so every edit message is refused, whoever sends it. */
public class NetEditRefusal
{
    public static void registerHandler()
    {
        for(String id : new String[]{"quest_edit", "chapter_edit", "station_edit", "import"})
        {
            PacketTypeRegistry.INSTANCE.registerServerHandler(new ResourceLocation("betterquesting:" + id), (message, sender) -> refuse(sender, id));
        }
    }

    private static void refuse(EntityPlayer sender, String id)
    {
        BetterQuesting.logger.log(Level.WARN, "Refused a " + id + " message from " + sender.getName() + (sender.isOp() ? "" : ", who is not OP"));
        sender.sendMessage(sender.isOp() ? "betterquesting.refuse.editing" : "betterquesting.refuse.not_op");
    }
}

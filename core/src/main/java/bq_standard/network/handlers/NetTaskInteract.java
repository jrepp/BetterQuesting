package bq_standard.network.handlers;

import betterquesting.network.PacketSender;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.EntityPlayer;
import betterquesting.network.PacketTypeRegistry;
import bq_standard.handlers.EventHandler;
import betterquesting.compat.mc.EnumHand;

public class NetTaskInteract
{
    private static final ResourceLocation ID_NAME = new ResourceLocation("bq_standard:task_interact");

    public static void registerHandler()
    {
        PacketTypeRegistry.INSTANCE.registerServerHandler(ID_NAME, NetTaskInteract::onServer);
    }

    // A swing or use into empty air, which only the client sees
    private static void onServer(NBTTagCompound message, EntityPlayer player)
    {
        EnumHand hand = message.getBoolean("isMainHand") ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
        EventHandler.INSTANCE.onAirInteract(player, hand, message.getBoolean("isHit"));
    }

    public static void requestInteraction(boolean isHit, boolean isMainHand)
    {
        NBTTagCompound payload = new NBTTagCompound();
        payload.setBoolean("isMainHand", isMainHand);
        payload.setBoolean("isHit", isHit);
        PacketSender.INSTANCE.sendToServer(ID_NAME, payload);
    }
}

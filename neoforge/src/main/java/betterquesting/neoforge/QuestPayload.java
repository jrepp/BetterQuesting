package betterquesting.neoforge;

import betterquesting.server.QuestServer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** One piece of a message of the mod, in the same bytes as on Fabric. */
record QuestPayload(byte[] frame) implements CustomPacketPayload
{
    static final Type<QuestPayload> TYPE = new Type<>(ResourceLocation.parse(QuestServer.CHANNEL));
    static final StreamCodec<FriendlyByteBuf, QuestPayload> CODEC = StreamCodec.of((buf, payload) -> buf.writeBytes(payload.frame), QuestPayload::read);

    private static QuestPayload read(FriendlyByteBuf buf)
    {
        int size = buf.readableBytes();

        if(size > QuestServer.MAX_FRAME)
        {
            buf.skipBytes(size);
            return new QuestPayload(new byte[0]);
        }

        byte[] frame = new byte[size];
        buf.readBytes(frame);
        return new QuestPayload(frame);
    }

    @Override
    public Type<QuestPayload> type() { return TYPE; }
}

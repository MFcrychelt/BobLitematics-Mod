package me.minecavern.litematicasync;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SyncPayload(byte[] rawBytes) implements CustomPacketPayload {
    public static final int MAX_PACKET_BYTES = 65_536;
    public static final Identifier CHANNEL_ID = Identifier.fromNamespaceAndPath("minecavern", "litematica_sync");
    public static final Type<SyncPayload> TYPE = new Type<>(CHANNEL_ID);

    public static final StreamCodec<FriendlyByteBuf, SyncPayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeBytes(payload.rawBytes()),
            buf -> {
                int len = buf.readableBytes();
                if (len <= 0 || len > MAX_PACKET_BYTES) {
                    if (len > 0) buf.skipBytes(len);
                    return new SyncPayload(new byte[0]);
                }
                byte[] data = new byte[len];
                buf.readBytes(data);
                return new SyncPayload(data);
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

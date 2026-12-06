package me.minecavern.litematicasync;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record UploadPayload(byte[] rawBytes) implements CustomPacketPayload {
    public static final Identifier CHANNEL_ID = Identifier.fromNamespaceAndPath("minecavern", "litematica_upload");
    public static final Type<UploadPayload> TYPE = new Type<>(CHANNEL_ID);

    public static final StreamCodec<FriendlyByteBuf, UploadPayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeBytes(payload.rawBytes()),
            buf -> {
                byte[] data = new byte[buf.readableBytes()];
                buf.readBytes(data);
                return new UploadPayload(data);
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

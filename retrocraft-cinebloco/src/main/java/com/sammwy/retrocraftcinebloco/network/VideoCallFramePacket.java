package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.call.CallManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Bidirectional live JPEG video frame packet for PeraPhone Video Calls.
 * Client captures camera frame via CineBloco Visor, compresses to JPEG, sends C2S,
 * and server relays S2C to all accepted peers in the active call.
 */
public class VideoCallFramePacket {

    private static final int MAX_BYTES = 32_768;

    private final UUID senderId;
    private final int width;
    private final int height;
    private final boolean frontCamera;
    private final byte[] jpegData;

    public VideoCallFramePacket(UUID senderId, int width, int height, boolean frontCamera, byte[] jpegData) {
        this.senderId = senderId != null ? senderId : new UUID(0L, 0L);
        this.width = width;
        this.height = height;
        this.frontCamera = frontCamera;
        this.jpegData = jpegData != null ? jpegData : new byte[0];
    }

    public static void encode(VideoCallFramePacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.senderId);
        buf.writeVarInt(msg.width);
        buf.writeVarInt(msg.height);
        buf.writeBoolean(msg.frontCamera);
        int len = Math.min(msg.jpegData.length, MAX_BYTES);
        buf.writeVarInt(len);
        buf.writeBytes(msg.jpegData, 0, len);
    }

    public static VideoCallFramePacket decode(FriendlyByteBuf buf) {
        UUID senderId = buf.readUUID();
        int w = buf.readVarInt();
        int h = buf.readVarInt();
        boolean front = buf.readBoolean();
        int len = Math.max(0, Math.min(buf.readVarInt(), MAX_BYTES));
        byte[] data = new byte[len];
        buf.readBytes(data);
        return new VideoCallFramePacket(senderId, w, h, front, data);
    }

    public static void handle(VideoCallFramePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkDirection dir = ctx.get().getDirection();
        if (dir == NetworkDirection.PLAY_TO_SERVER) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sender = ctx.get().getSender();
                if (sender != null) {
                    CallManager.get().relayVideoFrame(sender, msg.width, msg.height, msg.frontCamera, msg.jpegData);
                }
            });
        } else if (dir == NetworkDirection.PLAY_TO_CLIENT) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.sammwy.retrocraftcinebloco.client.call.CallClientManager.get().onReceiveVideoFrame(
                            msg.senderId,
                            msg.width,
                            msg.height,
                            msg.frontCamera,
                            msg.jpegData
                    )
            ));
        }
        ctx.get().setPacketHandled(true);
    }
}

package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.call.CallModels;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server -> Client state sync for active/incoming/ended PeraPhone Voice & Video Calls
 * plus live online player contacts directory.
 */
public class SyncCallStatePacket {

    private final CallModels.CallSessionView view;
    private final String ownPhoneNumber;
    private final List<CallModels.ContactEntry> contacts;
    private final String notice;
    private final String dtmfDigit;

    public SyncCallStatePacket(
            CallModels.CallSessionView view,
            String ownPhoneNumber,
            List<CallModels.ContactEntry> contacts,
            String notice,
            String dtmfDigit
    ) {
        this.view = view != null ? view : CallModels.CallSessionView.EMPTY;
        this.ownPhoneNumber = ownPhoneNumber != null ? ownPhoneNumber : "";
        this.contacts = contacts != null ? contacts : Collections.emptyList();
        this.notice = notice != null ? notice : "";
        this.dtmfDigit = dtmfDigit != null ? dtmfDigit : "";
    }

    public static void encode(SyncCallStatePacket msg, FriendlyByteBuf buf) {
        msg.view.encode(buf);
        buf.writeUtf(msg.ownPhoneNumber, 24);
        buf.writeVarInt(msg.contacts.size());
        for (CallModels.ContactEntry c : msg.contacts) {
            c.encode(buf);
        }
        buf.writeUtf(msg.notice, 96);
        buf.writeUtf(msg.dtmfDigit, 4);
    }

    public static SyncCallStatePacket decode(FriendlyByteBuf buf) {
        CallModels.CallSessionView view = CallModels.CallSessionView.decode(buf);
        String ownNum = buf.readUtf(24);
        int count = Math.min(buf.readVarInt(), 256);
        List<CallModels.ContactEntry> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(CallModels.ContactEntry.decode(buf));
        }
        String notice = buf.readUtf(96);
        String dtmf = buf.readUtf(4);
        return new SyncCallStatePacket(view, ownNum, list, notice, dtmf);
    }

    public static void handle(SyncCallStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.sammwy.retrocraftcinebloco.client.call.CallClientManager.get().onSyncPacket(
                        msg.view,
                        msg.ownPhoneNumber,
                        msg.contacts,
                        msg.notice,
                        msg.dtmfDigit
                )
        ));
        ctx.get().setPacketHandled(true);
    }
}

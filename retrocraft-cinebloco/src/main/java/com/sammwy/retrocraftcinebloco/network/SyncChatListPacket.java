package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.chat.ChatClientCache;
import com.sammwy.retrocraftcinebloco.chat.ChatConversation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class SyncChatListPacket {

    private final List<ChatConversation> conversations;

    public SyncChatListPacket(List<ChatConversation> conversations) {
        this.conversations = conversations != null ? conversations : new ArrayList<>();
    }

    public static void encode(SyncChatListPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.conversations.size());
        for (ChatConversation c : msg.conversations) {
            c.encode(buf);
        }
    }

    public static SyncChatListPacket decode(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<ChatConversation> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(ChatConversation.decode(buf));
        }
        return new SyncChatListPacket(list);
    }

    public static void handle(SyncChatListPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> ChatClientCache.setConversations(msg.conversations)
        ));
        ctx.get().setPacketHandled(true);
    }
}


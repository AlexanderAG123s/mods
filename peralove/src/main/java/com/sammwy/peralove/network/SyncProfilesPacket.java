package com.sammwy.peralove.network;

import com.sammwy.peralove.client.PeraLoveClientCache;
import com.sammwy.peralove.relationship.NpcProfile;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class SyncProfilesPacket {

    private final List<NpcProfile> profiles;

    public SyncProfilesPacket(List<NpcProfile> profiles) {
        this.profiles = profiles != null ? profiles : new ArrayList<>();
    }

    public static void encode(SyncProfilesPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.profiles.size());
        for (NpcProfile p : msg.profiles) {
            p.encode(buf);
        }
    }

    public static SyncProfilesPacket decode(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<NpcProfile> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(NpcProfile.decode(buf));
        }
        return new SyncProfilesPacket(list);
    }

    public static void handle(SyncProfilesPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            PeraLoveClientCache.setProfiles(msg.profiles);
        });
        ctx.get().setPacketHandled(true);
    }
}


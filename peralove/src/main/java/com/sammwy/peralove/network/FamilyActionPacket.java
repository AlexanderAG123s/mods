package com.sammwy.peralove.network;

import com.sammwy.peralove.family.ChildProfile;
import com.sammwy.peralove.family.FamilyManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class FamilyActionPacket {

    public enum Action {
        ADOPT,
        SET_CHORE
    }

    private final Action action;
    private final String spouseId;
    private final String childName;
    private final String gender;
    private final String childId;
    private final ChildProfile.Chore chore;

    public FamilyActionPacket(Action action, String spouseId, String childName, String gender, String childId, ChildProfile.Chore chore) {
        this.action = action;
        this.spouseId = spouseId != null ? spouseId : "";
        this.childName = childName != null ? childName : "";
        this.gender = gender != null ? gender : "Femenino";
        this.childId = childId != null ? childId : "";
        this.chore = chore != null ? chore : ChildProfile.Chore.IDLE;
    }

    public static FamilyActionPacket adopt(String spouseId, String childName, String gender) {
        return new FamilyActionPacket(Action.ADOPT, spouseId, childName, gender, "", ChildProfile.Chore.IDLE);
    }

    public static FamilyActionPacket setChore(String childId, ChildProfile.Chore chore) {
        return new FamilyActionPacket(Action.SET_CHORE, "", "", "", childId, chore);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(action);
        buf.writeUtf(spouseId);
        buf.writeUtf(childName);
        buf.writeUtf(gender);
        buf.writeUtf(childId);
        buf.writeEnum(chore);
    }

    public static FamilyActionPacket decode(FriendlyByteBuf buf) {
        Action action = buf.readEnum(Action.class);
        String spouseId = buf.readUtf();
        String childName = buf.readUtf();
        String gender = buf.readUtf();
        String childId = buf.readUtf();
        ChildProfile.Chore chore = buf.readEnum(ChildProfile.Chore.class);
        return new FamilyActionPacket(action, spouseId, childName, gender, childId, chore);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            if (action == Action.ADOPT) {
                FamilyManager.get().adoptChild(player, spouseId, childName, gender);
            } else if (action == Action.SET_CHORE) {
                FamilyManager.get().assignChore(player, childId, chore);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}


package com.sammwy.perapay.bank;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class BankSavedData extends SavedData {

    public static final String FILE_ID = "perapay_bank";

    public static BankSavedData load(CompoundTag tag) {
        BankSavedData data = new BankSavedData();
        BankManager.get().loadFromTag(tag);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        return BankManager.get().saveToTag(tag);
    }

    public static BankSavedData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                BankSavedData::load,
                BankSavedData::new,
                FILE_ID
        );
    }
}


package com.sammwy.perapay.network;

import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.bank.Transaction;
import com.sammwy.perapay.block.VendingMachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class VendingActionPacket {

    public enum Type {
        BUY,
        SET_PRICE,
        RESTOCK,
        WITHDRAW_STOCK,
        SET_BUSINESS,
        COLLECT_EARNINGS
    }

    private final BlockPos pos;
    private final Type type;
    private final int slot;
    private final int price;
    private final String businessId;

    public VendingActionPacket(BlockPos pos, Type type, int slot, int price, String businessId) {
        this.pos = pos;
        this.type = type;
        this.slot = slot;
        this.price = price;
        this.businessId = businessId != null ? businessId : "";
    }

    public static VendingActionPacket buy(BlockPos pos, int slot) {
        return new VendingActionPacket(pos, Type.BUY, slot, 0, "");
    }

    public static VendingActionPacket setPrice(BlockPos pos, int slot, int price) {
        return new VendingActionPacket(pos, Type.SET_PRICE, slot, price, "");
    }

    public static VendingActionPacket restock(BlockPos pos, int slot) {
        return new VendingActionPacket(pos, Type.RESTOCK, slot, 0, "");
    }

    public static VendingActionPacket withdrawStock(BlockPos pos, int slot) {
        return new VendingActionPacket(pos, Type.WITHDRAW_STOCK, slot, 0, "");
    }

    public static VendingActionPacket setBusiness(BlockPos pos, String businessId) {
        return new VendingActionPacket(pos, Type.SET_BUSINESS, 0, 0, businessId);
    }

    public static VendingActionPacket collectEarnings(BlockPos pos) {
        return new VendingActionPacket(pos, Type.COLLECT_EARNINGS, 0, 0, "");
    }

    public static void encode(VendingActionPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeEnum(msg.type);
        buf.writeVarInt(msg.slot);
        buf.writeVarInt(msg.price);
        buf.writeUtf(msg.businessId, 64);
    }

    public static VendingActionPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Type type = buf.readEnum(Type.class);
        int slot = buf.readVarInt();
        int price = buf.readVarInt();
        String businessId = buf.readUtf(64);
        return new VendingActionPacket(pos, type, slot, price, businessId);
    }

    public static void handle(VendingActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            Level level = player.level();
            if (!level.isLoaded(msg.pos)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5, msg.pos.getY() + 0.5, msg.pos.getZ() + 0.5) > 64.0) return;

            BlockEntity be = level.getBlockEntity(msg.pos);
            if (!(be instanceof VendingMachineBlockEntity vbe)) return;

            boolean isOwner = (vbe.ownerUUID != null && vbe.ownerUUID.equals(player.getUUID())) || player.hasPermissions(2);

            switch (msg.type) {
                case BUY -> {
                    vbe.purchase(player, msg.slot);
                }
                case SET_PRICE -> {
                    if (isOwner) {
                        vbe.setPrice(msg.slot, msg.price);
                        level.sendBlockUpdated(msg.pos, vbe.getBlockState(), vbe.getBlockState(), 3);
                    }
                }
                case RESTOCK -> {
                    if (isOwner) {
                        ItemStack held = player.getMainHandItem();
                        if (!held.isEmpty()) {
                            ItemStack inSlot = vbe.getItems().get(msg.slot);
                            if (inSlot.isEmpty()) {
                                vbe.getItems().set(msg.slot, held.copy());
                                held.setCount(0);
                            } else if (ItemStack.isSameItemSameTags(inSlot, held)) {
                                int canAdd = inSlot.getMaxStackSize() - inSlot.getCount();
                                int add = Math.min(canAdd, held.getCount());
                                inSlot.grow(add);
                                held.shrink(add);
                            }
                            vbe.setChanged();
                            level.sendBlockUpdated(msg.pos, vbe.getBlockState(), vbe.getBlockState(), 3);
                        } else {
                            player.displayClientMessage(Component.literal("§c❌ Sostén en tu mano el objeto que deseas añadir a este estante."), true);
                        }
                    }
                }
                case WITHDRAW_STOCK -> {
                    if (isOwner) {
                        ItemStack inSlot = vbe.getItems().get(msg.slot);
                        if (!inSlot.isEmpty()) {
                            if (!player.getInventory().add(inSlot)) {
                                player.drop(inSlot, false);
                            }
                            vbe.getItems().set(msg.slot, ItemStack.EMPTY);
                            vbe.setChanged();
                            level.sendBlockUpdated(msg.pos, vbe.getBlockState(), vbe.getBlockState(), 3);
                        }
                    }
                }
                case SET_BUSINESS -> {
                    if (isOwner) {
                        vbe.businessId = msg.businessId;
                        vbe.setChanged();
                        level.sendBlockUpdated(msg.pos, vbe.getBlockState(), vbe.getBlockState(), 3);
                        player.displayClientMessage(Component.literal("§a✔ Expendedora vinculada a la cuenta de negocio: §e" + msg.businessId), false);
                    }
                }
                case COLLECT_EARNINGS -> {
                    if (isOwner && vbe.totalEarnings > 0) {
                        long earnings = vbe.totalEarnings;
                        vbe.totalEarnings = 0;
                        vbe.setChanged();
                        level.sendBlockUpdated(msg.pos, vbe.getBlockState(), vbe.getBlockState(), 3);

                        BankAccount acc = BankManager.get().getOrCreateAccount(player);
                        acc.deposit(earnings, "Expendedora NFC", "Recaudo de Ventas", Transaction.Category.MERCHANT_PURCHASE);
                        BankManager.get().syncToPlayer(player, acc);
                        player.displayClientMessage(Component.literal("§a✔ Retiraste §e+" + earnings + " 🟩 §ade ganancias de tu expendedora."), false);
                    }
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}


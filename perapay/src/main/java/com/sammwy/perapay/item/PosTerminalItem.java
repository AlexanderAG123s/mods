package com.sammwy.perapay.item;

import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.bank.Transaction;
import com.sammwy.perapay.client.PosTerminalClientHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PosTerminalItem extends Item {

    public PosTerminalItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PosTerminalClientHandler.openScreen(stack, hand));
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof Player customer && !player.level().isClientSide()) {
            CompoundTag tag = stack.getOrCreateTag();
            int charge = tag.contains("ChargeAmount") ? tag.getInt("ChargeAmount") : 5;

            ServerPlayer merchantPlayer = (ServerPlayer) player;
            ServerPlayer customerPlayer = (ServerPlayer) customer;

            boolean success = BankManager.get().executePosCharge(merchantPlayer, customerPlayer, charge, "Cobro Directo POS");
            return success ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        int charge = (tag != null && tag.contains("ChargeAmount")) ? tag.getInt("ChargeAmount") : 5;
        tooltip.add(Component.literal("§6Terminal POS PeraPay (Contactless / NFC)"));
        tooltip.add(Component.literal("§7Tarifa configurada: §e" + charge + " Esmeraldas"));
        tooltip.add(Component.literal("§8• Clic derecho: Abrir Terminal y Teclado Táctil"));
        tooltip.add(Component.literal("§8• Clic en cliente: Cobro NFC directo"));
    }
}


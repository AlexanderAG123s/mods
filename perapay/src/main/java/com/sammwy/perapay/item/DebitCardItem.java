package com.sammwy.perapay.item;

import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.bank.CardTier;
import com.sammwy.perapay.network.BankActionPacket;
import com.sammwy.perapay.network.PeraPayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class DebitCardItem extends Item {

    public DebitCardItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            PeraPayNetworking.sendToServer(BankActionPacket.requestSync());
            BankAccount acc = BankManager.getClientAccount();
            if (acc != null) {
                player.displayClientMessage(Component.literal("§6💳 Tarjeta " + acc.tier.displayName + " §f| Saldo: §a" + acc.balance + " Créditos/Esmeraldas"), true);
            } else {
                player.displayClientMessage(Component.literal("§7💳 Sincronizando tarjeta con el banco..."), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("OwnerName")) {
            String owner = tag.getString("OwnerName");
            String num = tag.contains("CardNum") ? tag.getString("CardNum") : "4532 •••• •••• 0000";
            CardTier tier = CardTier.byIndex(tag.getInt("Tier"));

            tooltip.add(Component.literal("Titular: §f@" + owner));
            tooltip.add(Component.literal("Número: §7" + num));
            tooltip.add(Component.literal("Gama: §6" + tier.displayName + " §8(" + tier.finishName + ")"));
            tooltip.add(Component.literal("§a✔ Chip Contactless / NFC Activo"));
        } else {
            tooltip.add(Component.literal("§7Tarjeta PeraPay Oficial").withStyle(ChatFormatting.ITALIC));
            tooltip.add(Component.literal("§8Haz clic derecho para sincronizar con tu cuenta bancaria."));
        }
    }
}


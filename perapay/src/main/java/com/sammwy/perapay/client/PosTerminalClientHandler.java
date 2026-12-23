package com.sammwy.perapay.client;

import com.sammwy.perapay.block.VendingMachineBlockEntity;
import com.sammwy.perapay.client.gui.AtmScreen;
import com.sammwy.perapay.client.gui.PosTerminalScreen;
import com.sammwy.perapay.client.gui.VendingMachineScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Client-only screen opener helper to keep common Block/Item classes 100% safe on DEDICATED_SERVER.
 */
public class PosTerminalClientHandler {

    public static void openScreen(ItemStack stack, InteractionHand hand) {
        Minecraft.getInstance().setScreen(new PosTerminalScreen(stack, hand));
    }

    public static void openAtmScreen() {
        Minecraft.getInstance().setScreen(new AtmScreen());
    }

    public static void openVendingScreen(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        BlockEntity be = mc.level.getBlockEntity(pos);
        if (be instanceof VendingMachineBlockEntity vbe) {
            mc.setScreen(new VendingMachineScreen(vbe));
        }
    }
}

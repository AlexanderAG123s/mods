package com.sammwy.perapay.block;

import com.sammwy.perapay.client.PosTerminalClientHandler;
import com.sammwy.perapay.network.BankActionPacket;
import com.sammwy.perapay.network.PeraPayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class AtmBlock extends Block {

    public AtmBlock() {
        super(BlockBehaviour.Properties.of()
                .strength(3.5f, 6.0f)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) {
            PeraPayNetworking.sendToServer(BankActionPacket.requestSync());
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> PosTerminalClientHandler::openAtmScreen);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}

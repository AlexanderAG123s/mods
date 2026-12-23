package com.sammwy.perapay;

import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.block.AtmBlock;
import com.sammwy.perapay.item.DebitCardItem;
import com.sammwy.perapay.item.PosTerminalItem;
import com.sammwy.perapay.network.PeraPayNetworking;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(PeraPayMod.MOD_ID)
public class PeraPayMod {

    public static final String MOD_ID = "perapay";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    // Blocks
    public static final RegistryObject<Block> ATM_BLOCK = BLOCKS.register("atm", AtmBlock::new);
    public static final RegistryObject<Block> VENDING_MACHINE_BLOCK = BLOCKS.register("vending_machine", com.sammwy.perapay.block.VendingMachineBlock::new);

    // Block Entities
    public static final RegistryObject<BlockEntityType<com.sammwy.perapay.block.VendingMachineBlockEntity>> VENDING_MACHINE_BE = BLOCK_ENTITIES.register("vending_machine",
            () -> BlockEntityType.Builder.of(com.sammwy.perapay.block.VendingMachineBlockEntity::new, VENDING_MACHINE_BLOCK.get()).build(null));

    // Items
    public static final RegistryObject<Item> DEBIT_CARD = ITEMS.register("debit_card", DebitCardItem::new);
    public static final RegistryObject<Item> POS_TERMINAL = ITEMS.register("pos_terminal", PosTerminalItem::new);
    public static final RegistryObject<Item> ATM_ITEM = ITEMS.register("atm", () -> new BlockItem(ATM_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> VENDING_MACHINE_ITEM = ITEMS.register("vending_machine", () -> new BlockItem(VENDING_MACHINE_BLOCK.get(), new Item.Properties()));

    // Creative Tab
    public static final RegistryObject<CreativeModeTab> TAB = CREATIVE_TABS.register("perapay_tab", () -> CreativeModeTab.builder()
            .title(Component.literal("PeraPay: Finanzas & Tarjetas"))
            .icon(() -> new ItemStack(DEBIT_CARD.get()))
            .displayItems((params, output) -> {
                output.accept(DEBIT_CARD.get());
                output.accept(POS_TERMINAL.get());
                output.accept(ATM_ITEM.get());
                output.accept(VENDING_MACHINE_ITEM.get());
            })
            .build());

    public PeraPayMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ITEMS.register(modBus);
        CREATIVE_TABS.register(modBus);

        modBus.addListener(this::setup);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStarted);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopping);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLogin);
        MinecraftForge.EVENT_BUS.addListener(this::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);

        LOGGER.info("[PeraPay] Mod loaded! Modern banking, debit cards, ATMs, POS terminals, Vending Machines & PeraWallet initialized.");
    }

    private void setup(final FMLCommonSetupEvent event) {
        event.enqueueWork(PeraPayNetworking::register);
    }

    private void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent event) {
        BankManager.get().ensureLoaded(event.getServer());
    }

    private void onServerStopping(net.minecraftforge.event.server.ServerStoppingEvent event) {
        BankManager.get().markDirty(event.getServer());
    }

    private void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        BankManager.get().clearRuntimeCache();
    }

    private void onServerTick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase == net.minecraftforge.event.TickEvent.Phase.END && event.getServer() != null) {
            BankManager.get().ensureLoaded(event.getServer());
            com.sammwy.perapay.stock.StockMarketManager.get().tick(event.getServer());
            com.sammwy.perapay.loan.LoanManager.get().tickDailyRepayments(event.getServer());
        }
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BankManager.get().ensureLoaded(player.serverLevel());
            BankAccount acc = BankManager.get().getOrCreateAccount(player);
            BankManager.get().syncToPlayer(player, acc);
        }
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        com.sammwy.perapay.command.PeraCashCommand.register(event.getDispatcher());
    }
}


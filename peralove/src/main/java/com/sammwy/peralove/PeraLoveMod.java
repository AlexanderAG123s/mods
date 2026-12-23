package com.sammwy.peralove;

import com.sammwy.peralove.item.*;
import com.sammwy.peralove.network.PeraLoveNetworking;
import com.sammwy.peralove.relationship.RelationshipManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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

@Mod(PeraLoveMod.MOD_ID)
public class PeraLoveMod {

    public static final String MOD_ID = "peralove";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    // Items
    public static final RegistryObject<Item> ENGAGEMENT_RING = ITEMS.register("engagement_ring", EngagementRingItem::new);
    public static final RegistryObject<Item> WEDDING_RING = ITEMS.register("wedding_ring", WeddingRingItem::new);
    public static final RegistryObject<Item> BOUQUET = ITEMS.register("bouquet", BouquetItem::new);
    public static final RegistryObject<Item> CHOCOLATE_BOX = ITEMS.register("chocolate_box", ChocolateBoxItem::new);
    public static final RegistryObject<Item> LOVE_LETTER = ITEMS.register("love_letter", LoveLetterItem::new);

    // Creative Tab
    public static final RegistryObject<CreativeModeTab> TAB = CREATIVE_TABS.register("peralove_tab", () -> CreativeModeTab.builder()
            .title(Component.literal("PeraLove: Citas & Familias con IA"))
            .icon(() -> new ItemStack(ENGAGEMENT_RING.get()))
            .displayItems((params, output) -> {
                output.accept(ENGAGEMENT_RING.get());
                output.accept(WEDDING_RING.get());
                output.accept(BOUQUET.get());
                output.accept(CHOCOLATE_BOX.get());
                output.accept(LOVE_LETTER.get());
            })
            .build());

    public PeraLoveMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ITEMS.register(modBus);
        CREATIVE_TABS.register(modBus);

        modBus.addListener(this::setup);
        MinecraftForge.EVENT_BUS.register(new com.sammwy.peralove.event.PeraLoveWorldEvents());
        MinecraftForge.EVENT_BUS.register(new com.sammwy.peralove.event.SocialStatsEvents());
        MinecraftForge.EVENT_BUS.register(com.sammwy.peralove.economy.HouseholdManager.get());
        MinecraftForge.EVENT_BUS.register(com.sammwy.peralove.family.FamilyManager.get());
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLogin);
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);

        LOGGER.info("[PeraLove] Mod loaded! Relationships, families, PeraMatch (Tinder), Social Stats & LLM AI initialized.");
    }

    private void setup(final FMLCommonSetupEvent event) {
        event.enqueueWork(PeraLoveNetworking::register);
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RelationshipManager.get().syncToPlayer(player);
            com.sammwy.peralove.social.SocialStatsManager.get().syncToPlayer(player);
        }
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        com.sammwy.peralove.command.PeraLoveCommand.register(event.getDispatcher());
    }
}


package com.sammwy.retrocraftcinebloco.shop;

import com.sammwy.retrocraftcinebloco.crypto.MiningHardwareBridge;
import com.sammwy.retrocraftcinebloco.economy.EconomyEngine;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.SyncShopPacket;
import com.sammwy.retrocraftcinebloco.shop.ShopModels.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ShopManager: Persistent Rotating Storefront, Dynamic NPC Wholesale Market,
 * and P2P Player Marketplace (SavedData backed).
 */
public class ShopManager extends SavedData {

    private static final String DATA_NAME = "retrocraft_perashop_state";
    private static ShopManager fallbackInstance;

    public static final double MARKETPLACE_TAX_RATE = 0.05; // 5% P2P fee
    public static final long ROTATION_INTERVAL_MS = 20L * 60L * 1000L; // Rotates every 20 real minutes (1 MC day)
    private static final int ROTATION_SLOTS = 8;

    private final List<WholesaleItem> wholesaleCatalog = new ArrayList<>();
    private final List<CatalogTemplate> rotationPool = new ArrayList<>();

    // Current rotating storefront & persistent listings
    private final List<OfficialStoreItem> currentRotation = new ArrayList<>();
    private final Map<String, PlayerListing> activeListings = new ConcurrentHashMap<>();

    private int rotationCycle = 1;
    private long nextRotationEpochMs = 0L;
    private int tickCounter = 0;
    private final Random random = new Random();

    private record CatalogTemplate(
            String id, String name, String category,
            String itemId, Item fallbackItem, int count,
            double basePrice, Rarity rarity, int minStock, int maxStock
    ) {
        ItemStack buildStack() {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemId));
            if (item == null || item == Items.AIR) {
                item = fallbackItem;
            }
            return new ItemStack(item, count);
        }
    }

    public ShopManager() {
        initWholesaleCatalog();
        initRotationPool();
        rotateStorefront(null, false);
    }

    public static ShopManager get() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            ServerLevel overworld = server.overworld();
            if (overworld != null) {
                return overworld.getDataStorage().computeIfAbsent(
                        ShopManager::load,
                        ShopManager::new,
                        DATA_NAME
                );
            }
        }
        if (fallbackInstance == null) {
            fallbackInstance = new ShopManager();
        }
        return fallbackInstance;
    }

    private void initWholesaleCatalog() {
        // Agricultura
        wholesaleCatalog.add(new WholesaleItem("wheat", "Trigo de Granja", "Agricultura", new ItemStack(Items.WHEAT, 64), 64, 22.0));
        wholesaleCatalog.add(new WholesaleItem("potato", "Papas Cosechadas", "Agricultura", new ItemStack(Items.POTATO, 64), 64, 22.0));
        wholesaleCatalog.add(new WholesaleItem("carrot", "Zanahorias Dulces", "Agricultura", new ItemStack(Items.CARROT, 64), 64, 22.0));
        wholesaleCatalog.add(new WholesaleItem("cooked_beef", "Filete Cocinado", "Agricultura", new ItemStack(Items.COOKED_BEEF, 32), 32, 34.0));
        wholesaleCatalog.add(new WholesaleItem("bread", "Pan Horneado", "Agricultura", new ItemStack(Items.BREAD, 32), 32, 18.0));
        wholesaleCatalog.add(new WholesaleItem("sugar_cane", "Cana de Azucar", "Agricultura", new ItemStack(Items.SUGAR_CANE, 64), 64, 20.0));

        // Mineria
        wholesaleCatalog.add(new WholesaleItem("coal", "Carbon Fosil", "Mineria", new ItemStack(Items.COAL, 32), 32, 22.0));
        wholesaleCatalog.add(new WholesaleItem("iron_ingot", "Lingote de Hierro", "Mineria", new ItemStack(Items.IRON_INGOT, 16), 16, 38.0));
        wholesaleCatalog.add(new WholesaleItem("copper_ingot", "Lingote de Cobre", "Mineria", new ItemStack(Items.COPPER_INGOT, 32), 32, 26.0));
        wholesaleCatalog.add(new WholesaleItem("gold_ingot", "Lingote de Oro", "Mineria", new ItemStack(Items.GOLD_INGOT, 16), 16, 55.0));
        wholesaleCatalog.add(new WholesaleItem("diamond", "Diamante Puro", "Mineria", new ItemStack(Items.DIAMOND, 1), 1, 125.0));
        wholesaleCatalog.add(new WholesaleItem("amethyst_shard", "Cristal de Amatista", "Mineria", new ItemStack(Items.AMETHYST_SHARD, 16), 16, 24.0));

        // Maderas
        wholesaleCatalog.add(new WholesaleItem("oak_log", "Tronco de Roble", "Maderas", new ItemStack(Items.OAK_LOG, 64), 64, 20.0));
        wholesaleCatalog.add(new WholesaleItem("spruce_log", "Tronco de Abeto", "Maderas", new ItemStack(Items.SPRUCE_LOG, 64), 64, 20.0));
        wholesaleCatalog.add(new WholesaleItem("birch_log", "Tronco de Abedul", "Maderas", new ItemStack(Items.BIRCH_LOG, 64), 64, 20.0));

        // Caza
        wholesaleCatalog.add(new WholesaleItem("gunpowder", "Polvora Explosiva", "Caza", new ItemStack(Items.GUNPOWDER, 16), 16, 30.0));
        wholesaleCatalog.add(new WholesaleItem("bone", "Huesos Limpios", "Caza", new ItemStack(Items.BONE, 32), 32, 18.0));
        wholesaleCatalog.add(new WholesaleItem("string", "Hilo Resistente", "Caza", new ItemStack(Items.STRING, 32), 32, 16.0));
        wholesaleCatalog.add(new WholesaleItem("ender_pearl", "Perla de Ender", "Caza", new ItemStack(Items.ENDER_PEARL, 4), 4, 48.0));
    }

    private void initRotationPool() {
        String elec = MiningHardwareBridge.ADV_ELEC_NS;

        // Tecnologia, Energia & Mineria (calibrated for $200/5min = $2,400/h server income)
        rotationPool.add(new CatalogTemplate("rot_gpu", "Tarjeta Grafica GPU", "Hardware", elec + ":gpu", Items.DIAMOND, 1, 6500.0, Rarity.EPIC, 1, 2));
        rotationPool.add(new CatalogTemplate("rot_cpu", "Procesador CPU", "Hardware", elec + ":cpu", Items.EMERALD, 1, 3600.0, Rarity.RARE, 1, 3));
        rotationPool.add(new CatalogTemplate("rot_server", "Servidor Blade", "Hardware", elec + ":server", Items.IRON_BLOCK, 1, 4800.0, Rarity.EPIC, 1, 3));
        rotationPool.add(new CatalogTemplate("rot_rack", "Rack de Servidores", "Hardware", elec + ":server_rack", Items.NETHERITE_SCRAP, 1, 9500.0, Rarity.LEGENDARY, 1, 2));
        rotationPool.add(new CatalogTemplate("rot_alternator", "Alternador FE", "Create", "createaddition:alternator", Items.COPPER_BLOCK, 1, 2800.0, Rarity.RARE, 2, 3));
        rotationPool.add(new CatalogTemplate("rot_accumulator", "Acumulador Modular", "Create", "createaddition:modular_accumulator", Items.GOLD_BLOCK, 1, 2400.0, Rarity.RARE, 2, 4));
        rotationPool.add(new CatalogTemplate("rot_brass", "Carcasa de Laton", "Create", "create:brass_casing", Items.GOLD_INGOT, 8, 1100.0, Rarity.COMMON, 3, 6));
        rotationPool.add(new CatalogTemplate("rot_precision", "Mecanismo de Precision", "Create", "create:precision_mechanism", Items.CLOCK, 2, 5400.0, Rarity.EPIC, 1, 3));
        rotationPool.add(new CatalogTemplate("rot_blaze_burner", "Quemador de Blaze", "Create", "create:blaze_burner", Items.BLAZE_ROD, 1, 2600.0, Rarity.RARE, 2, 3));
        rotationPool.add(new CatalogTemplate("rot_mech_arm", "Brazo Mecanico", "Create", "create:mechanical_arm", Items.PISTON, 1, 6200.0, Rarity.EPIC, 1, 2));

        // Refrigeracion & Club (DJ Nightclub)
        rotationPool.add(new CatalogTemplate("rot_wall_fan", "Ventilador Industrial", "Refrigeracion", "dj_nightclub:wall_fan", Items.IRON_BARS, 2, 2200.0, Rarity.RARE, 2, 4));
        rotationPool.add(new CatalogTemplate("rot_vent_duct", "Ducto de Ventilacion", "Refrigeracion", "dj_nightclub:ventilation_duct", Items.IRON_INGOT, 8, 950.0, Rarity.COMMON, 3, 6));
        rotationPool.add(new CatalogTemplate("rot_blue_ice", "Hielo Azul Criogenico", "Refrigeracion", "minecraft:blue_ice", Items.BLUE_ICE, 16, 2500.0, Rarity.RARE, 2, 4));
        rotationPool.add(new CatalogTemplate("rot_spotlight", "Foco Disco Pro", "Nightclub", "dj_nightclub:disco_spotlight", Items.SEA_LANTERN, 2, 2100.0, Rarity.RARE, 2, 4));
        rotationPool.add(new CatalogTemplate("rot_laser", "Laser de Escenario", "Nightclub", "dj_nightclub:laser", Items.END_ROD, 1, 5200.0, Rarity.EPIC, 1, 2));

        // Seguridad (SecurityCraft)
        rotationPool.add(new CatalogTemplate("rot_keypad_door", "Puerta Blindada Keypad", "Seguridad", "securitycraft:keypad_door_item", Items.IRON_DOOR, 1, 2900.0, Rarity.RARE, 2, 3));
        rotationPool.add(new CatalogTemplate("rot_retinal", "Escaner de Retina", "Seguridad", "securitycraft:retinal_scanner", Items.OBSERVER, 1, 5800.0, Rarity.EPIC, 1, 2));
        rotationPool.add(new CatalogTemplate("rot_camera", "Camara de Seguridad", "Seguridad", "securitycraft:security_camera", Items.DAYLIGHT_DETECTOR, 2, 2400.0, Rarity.RARE, 2, 4));

        // Magia & Cocina (Iron's Spellbooks / Farmers Delight / Cataclysm)
        rotationPool.add(new CatalogTemplate("rot_arcane_ess", "Esencia Arcana", "Magia", "irons_spellbooks:arcane_essence", Items.LAPIS_LAZULI, 16, 1200.0, Rarity.COMMON, 3, 6));
        rotationPool.add(new CatalogTemplate("rot_rare_ink", "Tinta Arcana Rara", "Magia", "irons_spellbooks:rare_ink", Items.AMETHYST_SHARD, 2, 4200.0, Rarity.RARE, 1, 3));
        rotationPool.add(new CatalogTemplate("rot_epic_ink", "Tinta Arcana Epica", "Magia", "irons_spellbooks:epic_ink", Items.ENDER_EYE, 1, 18500.0, Rarity.LEGENDARY, 1, 1));
        rotationPool.add(new CatalogTemplate("rot_cooking_pot", "Olla Profesional", "Cocina", "farmersdelight:cooking_pot", Items.CAULDRON, 1, 650.0, Rarity.COMMON, 3, 6));
        rotationPool.add(new CatalogTemplate("rot_ashes", "Cenizas Ardientes", "Cataclysm", "cataclysm:burning_ashes", Items.BLAZE_POWDER, 4, 7800.0, Rarity.EPIC, 1, 2));

        // Suministros Curados & Aventura (Vanilla)
        rotationPool.add(new CatalogTemplate("rot_gapple", "Manzana Dorada", "Suministros", "minecraft:golden_apple", Items.GOLDEN_APPLE, 4, 650.0, Rarity.COMMON, 4, 8));
        rotationPool.add(new CatalogTemplate("rot_notch", "Manzana Encantada", "Especiales", "minecraft:enchanted_golden_apple", Items.ENCHANTED_GOLDEN_APPLE, 1, 16000.0, Rarity.LEGENDARY, 1, 1));
        rotationPool.add(new CatalogTemplate("rot_scrap", "Fragmento Netherite", "Mineria", "minecraft:netherite_scrap", Items.NETHERITE_SCRAP, 2, 6800.0, Rarity.EPIC, 1, 2));
        rotationPool.add(new CatalogTemplate("rot_totem", "Totem de Inmortalidad", "Combate", "minecraft:totem_of_undying", Items.TOTEM_OF_UNDYING, 1, 14500.0, Rarity.LEGENDARY, 1, 1));
        rotationPool.add(new CatalogTemplate("rot_elytra", "Elitros de Vuelo", "Aventura", "minecraft:elytra", Items.ELYTRA, 1, 32000.0, Rarity.LEGENDARY, 1, 1));
        rotationPool.add(new CatalogTemplate("rot_shulker", "Caparazon de Shulker", "Almacen", "minecraft:shulker_shell", Items.SHULKER_SHELL, 2, 7200.0, Rarity.EPIC, 1, 2));
        rotationPool.add(new CatalogTemplate("rot_xp", "Frascos de Experiencia", "Suministros", "minecraft:experience_bottle", Items.EXPERIENCE_BOTTLE, 32, 900.0, Rarity.COMMON, 3, 6));
        rotationPool.add(new CatalogTemplate("rot_blaze", "Varas de Blaze", "Suministros", "minecraft:blaze_rod", Items.BLAZE_ROD, 8, 1050.0, Rarity.COMMON, 3, 6));
        rotationPool.add(new CatalogTemplate("rot_nametag", "Etiquetas de Nombre", "Utilidad", "minecraft:name_tag", Items.NAME_TAG, 4, 550.0, Rarity.COMMON, 3, 6));
        rotationPool.add(new CatalogTemplate("rot_saddle", "Montura Reforzada", "Aventura", "minecraft:saddle", Items.SADDLE, 1, 750.0, Rarity.COMMON, 3, 5));
        rotationPool.add(new CatalogTemplate("rot_heart", "Corazon del Mar", "Especiales", "minecraft:heart_of_the_sea", Items.HEART_OF_THE_SEA, 1, 8200.0, Rarity.EPIC, 1, 2));
    }

    // =========================================================================
    // SERVER TICK & AUTOMATIC STORE ROTATION
    // =========================================================================

    public void tickServer(MinecraftServer server) {
        tickCounter++;
        if (tickCounter % 40 != 0) return; // Check every 2 seconds

        long now = System.currentTimeMillis();
        if (nextRotationEpochMs <= 0L || now >= nextRotationEpochMs || currentRotation.isEmpty()) {
            rotateStorefront(server, nextRotationEpochMs > 0L);
        }
    }

    public synchronized void rotateStorefront(MinecraftServer server, boolean announce) {
        currentRotation.clear();

        List<CatalogTemplate> commonsAndRares = new ArrayList<>();
        List<CatalogTemplate> epicsAndLegendaries = new ArrayList<>();
        for (CatalogTemplate t : rotationPool) {
            if (t.rarity == Rarity.EPIC || t.rarity == Rarity.LEGENDARY) {
                epicsAndLegendaries.add(t);
            } else {
                commonsAndRares.add(t);
            }
        }
        Collections.shuffle(commonsAndRares, random);
        Collections.shuffle(epicsAndLegendaries, random);

        List<CatalogTemplate> picked = new ArrayList<>();
        // Pick 3 Epic/Legendary (slot 0 becomes Featured Flash Deal with 25%-45% discount)
        for (int i = 0; i < Math.min(3, epicsAndLegendaries.size()); i++) {
            picked.add(epicsAndLegendaries.get(i));
        }
        // Fill remaining slots up to 8 with Common/Rare
        for (int i = 0; i < commonsAndRares.size() && picked.size() < ROTATION_SLOTS; i++) {
            picked.add(commonsAndRares.get(i));
        }

        for (int i = 0; i < picked.size(); i++) {
            CatalogTemplate t = picked.get(i);
            boolean isFeatured = (i == 0);
            int discountPct = 0;
            if (isFeatured) {
                discountPct = 25 + random.nextInt(5) * 5; // 25% to 45% off
            } else if (random.nextDouble() < 0.25) {
                discountPct = 10 + random.nextInt(3) * 5; // 10% to 20% off
            }
            double finalPrice = Math.max(10.0, Math.round(t.basePrice * (1.0 - discountPct / 100.0)));
            int stock = t.minStock + random.nextInt(Math.max(1, t.maxStock - t.minStock + 1));

            currentRotation.add(new OfficialStoreItem(
                    t.id, t.name, t.category, t.buildStack(),
                    t.basePrice, finalPrice, discountPct,
                    t.rarity, isFeatured, stock, stock
            ));
        }

        shuffleDailyDemand();
        rotationCycle++;
        nextRotationEpochMs = System.currentTimeMillis() + ROTATION_INTERVAL_MS;
        setDirty();

        if (server != null && announce) {
            String featuredName = currentRotation.isEmpty() ? "" : currentRotation.get(0).name;
            String msg = "§b[PeraShop] §fCatalogo rotado (Ciclo #" + rotationCycle + "). Oferta destacada: §e" + featuredName;
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                sp.displayClientMessage(Component.literal(msg), false);
                syncToPlayer(sp);
            }
        }
    }

    public void shuffleDailyDemand() {
        for (WholesaleItem item : wholesaleCatalog) {
            item.currentMultiplier = 1.0;
        }
        List<WholesaleItem> copy = new ArrayList<>(wholesaleCatalog);
        Collections.shuffle(copy, random);

        // 4 High Demand items (+30% to +60%)
        for (int i = 0; i < Math.min(4, copy.size()); i++) {
            copy.get(i).currentMultiplier = 1.30 + (random.nextInt(7) * 0.05);
        }
        // 2 Oversupplied items (-15%)
        for (int i = 4; i < Math.min(6, copy.size()); i++) {
            copy.get(i).currentMultiplier = 0.85;
        }
    }

    public List<WholesaleItem> getWholesaleCatalog() { return wholesaleCatalog; }
    public List<OfficialStoreItem> getOfficialStoreCatalog() { return currentRotation; }
    public Collection<PlayerListing> getActiveListings() { return activeListings.values(); }
    public int getRotationCycle() { return rotationCycle; }
    public long getRemainingRotationMs() { return Math.max(0L, nextRotationEpochMs - System.currentTimeMillis()); }

    public void syncToPlayer(ServerPlayer player) {
        if (player == null) return;
        BridgeNetworking.sendToPlayer(SyncShopPacket.createFor(player), player);
    }

    // =========================================================================
    // 1. WHOLESALE NPC COMMERCE
    // =========================================================================

    public synchronized boolean sellToNpc(ServerPlayer player, String wholesaleId) {
        if (player == null || wholesaleId == null) return false;

        WholesaleItem item = wholesaleCatalog.stream()
                .filter(w -> w.id.equalsIgnoreCase(wholesaleId))
                .findFirst().orElse(null);
        if (item == null) return false;

        int countInInventory = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (ItemStack.isSameItem(stack, item.sampleStack)) {
                countInInventory += stack.getCount();
            }
        }

        if (countInInventory < item.requiredCount) {
            player.displayClientMessage(Component.literal("§c[PeraShop] Necesitas " + item.requiredCount + "x " + item.name + " (tienes " + countInInventory + ")."), true);
            return false;
        }

        int toRemove = item.requiredCount;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (ItemStack.isSameItem(stack, item.sampleStack)) {
                int take = Math.min(toRemove, stack.getCount());
                stack.shrink(take);
                toRemove -= take;
                if (toRemove <= 0) break;
            }
        }

        double payout = item.getFinalPayout();
        EconomyEngine.deposit(player, payout, "Venta Mayorista: " + item.name);
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.3f);
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                "§a[PeraShop] §fVendiste %dx %s por §a+$%.0f", item.requiredCount, item.name, payout)), true);
        return true;
    }

    // =========================================================================
    // 2. OFFICIAL ROTATING STORE BUY (WITH REAL LIMITED STOCK)
    // =========================================================================

    public synchronized boolean buyFromNpc(ServerPlayer player, String itemId) {
        if (player == null || itemId == null) return false;

        OfficialStoreItem item = currentRotation.stream()
                .filter(s -> s.id.equalsIgnoreCase(itemId))
                .findFirst().orElse(null);
        if (item == null) {
            player.displayClientMessage(Component.literal("§c[PeraShop] Este articulo ya roto del catalogo."), true);
            return false;
        }
        if (item.stock <= 0) {
            player.displayClientMessage(Component.literal("§c[PeraShop] Articulo agotado hasta la proxima rotacion."), true);
            return false;
        }

        if (EconomyEngine.getBalance(player) < item.price) {
            player.displayClientMessage(Component.literal("§c[PeraShop] Saldo bancario insuficiente. Cuesta " + EconomyEngine.format(item.price)), true);
            return false;
        }

        boolean paid = EconomyEngine.withdraw(player, item.price, "PeraShop: " + item.name);
        if (!paid) return false;

        item.stock = Math.max(0, item.stock - 1);
        setDirty();

        ItemStack toGive = item.itemStack.copy();
        if (!player.getInventory().add(toGive)) {
            player.drop(toGive, false);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.35f);
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                "§a[PeraShop] §fCompraste §e%s §fpor $%.0f §7(Stock restante: %d)", item.name, item.price, item.stock)), true);

        // Broadcast updated stock to all connected players
        MinecraftServer server = player.getServer();
        if (server != null) {
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                syncToPlayer(sp);
            }
        }
        return true;
    }

    // =========================================================================
    // 3. PLAYER MARKETPLACE (P2P PERSISTENT)
    // =========================================================================

    public synchronized boolean createListing(ServerPlayer player, int inventorySlot, double price) {
        if (player == null || price <= 0) return false;
        if (inventorySlot < 0 || inventorySlot >= player.getInventory().getContainerSize()) return false;

        ItemStack stack = player.getInventory().getItem(inventorySlot);
        if (stack.isEmpty()) return false;

        ItemStack listedStack = stack.copy();
        player.getInventory().setItem(inventorySlot, ItemStack.EMPTY);

        String id = UUID.randomUUID().toString().substring(0, 8);
        PlayerListing listing = new PlayerListing(id, player.getUUID(), player.getGameProfile().getName(), listedStack, price);
        activeListings.put(id, listing);
        setDirty();

        player.displayClientMessage(Component.literal("§a[PeraShop] §fPublicaste §b" + listedStack.getHoverName().getString()
                + " §fpor " + EconomyEngine.format(price) + "."), false);
        return true;
    }

    public synchronized boolean buyListing(ServerPlayer buyer, String listingId) {
        if (buyer == null || listingId == null) return false;

        PlayerListing listing = activeListings.get(listingId);
        if (listing == null || listing.sold) {
            buyer.displayClientMessage(Component.literal("§c[PeraShop] Esta publicacion ya no esta disponible."), true);
            return false;
        }
        if (listing.sellerUuid.equals(buyer.getUUID())) {
            buyer.displayClientMessage(Component.literal("§c[PeraShop] No puedes comprar tu propia publicacion."), true);
            return false;
        }

        double price = listing.price;
        if (EconomyEngine.getBalance(buyer) < price) {
            buyer.displayClientMessage(Component.literal("§c[PeraShop] Saldo insuficiente. Cuesta " + EconomyEngine.format(price)), true);
            return false;
        }

        boolean paid = EconomyEngine.withdraw(buyer, price, "Mercado P2P: " + listing.itemStack.getHoverName().getString());
        if (!paid) return false;

        listing.sold = true;
        activeListings.remove(listingId);
        setDirty();

        double tax = price * MARKETPLACE_TAX_RATE;
        double sellerPayout = price - tax;

        ItemStack delivered = listing.itemStack.copy();
        if (!buyer.getInventory().add(delivered)) {
            buyer.drop(delivered, false);
        }

        ServerPlayer sellerPlayer = buyer.getServer() != null ? buyer.getServer().getPlayerList().getPlayer(listing.sellerUuid) : null;
        if (sellerPlayer != null) {
            EconomyEngine.deposit(sellerPlayer, sellerPayout, "Venta P2P (" + listing.itemStack.getHoverName().getString() + ")");
            sellerPlayer.displayClientMessage(Component.literal("§a[PeraShop] §fVendiste §b" + listing.itemStack.getHoverName().getString()
                    + " §fa @" + buyer.getGameProfile().getName() + " por §a+" + EconomyEngine.format(sellerPayout)), false);
            syncToPlayer(sellerPlayer);
        } else if (buyer.getServer() != null) {
            EconomyEngine.depositOffline(buyer.getServer(), listing.sellerUuid, listing.sellerName, sellerPayout,
                    "Venta P2P (" + listing.itemStack.getHoverName().getString() + ")");
        }

        return true;
    }

    public synchronized boolean cancelListing(ServerPlayer seller, String listingId) {
        if (seller == null || listingId == null) return false;

        PlayerListing listing = activeListings.get(listingId);
        if (listing == null || !listing.sellerUuid.equals(seller.getUUID())) return false;

        activeListings.remove(listingId);
        setDirty();

        ItemStack returned = listing.itemStack.copy();
        if (!seller.getInventory().add(returned)) {
            seller.drop(returned, false);
        }
        seller.displayClientMessage(Component.literal("§e[PeraShop] §fPublicacion cancelada. Item devuelto a tu inventario."), false);
        return true;
    }

    // =========================================================================
    // NBT PERSISTENCE
    // =========================================================================

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("Cycle", rotationCycle);
        tag.putLong("NextRotationMs", nextRotationEpochMs);

        ListTag rotList = new ListTag();
        for (OfficialStoreItem item : currentRotation) {
            rotList.add(item.toTag());
        }
        tag.put("Rotation", rotList);

        ListTag listTag = new ListTag();
        for (PlayerListing l : activeListings.values()) {
            if (!l.sold) listTag.add(l.toTag());
        }
        tag.put("Listings", listTag);

        CompoundTag multTag = new CompoundTag();
        for (WholesaleItem w : wholesaleCatalog) {
            multTag.putDouble(w.id, w.currentMultiplier);
        }
        tag.put("Multipliers", multTag);

        return tag;
    }

    public static ShopManager load(CompoundTag tag) {
        ShopManager sm = new ShopManager();
        sm.rotationCycle = Math.max(1, tag.getInt("Cycle"));
        sm.nextRotationEpochMs = tag.getLong("NextRotationMs");

        if (tag.contains("Rotation", Tag.TAG_LIST)) {
            ListTag rotList = tag.getList("Rotation", Tag.TAG_COMPOUND);
            if (!rotList.isEmpty()) {
                sm.currentRotation.clear();
                for (int i = 0; i < rotList.size(); i++) {
                    sm.currentRotation.add(OfficialStoreItem.fromTag(rotList.getCompound(i)));
                }
            }
        }

        if (tag.contains("Listings", Tag.TAG_LIST)) {
            ListTag listTag = tag.getList("Listings", Tag.TAG_COMPOUND);
            for (int i = 0; i < listTag.size(); i++) {
                PlayerListing l = PlayerListing.fromTag(listTag.getCompound(i));
                if (!l.sold && !l.itemStack.isEmpty()) {
                    sm.activeListings.put(l.listingId, l);
                }
            }
        }

        if (tag.contains("Multipliers", Tag.TAG_COMPOUND)) {
            CompoundTag multTag = tag.getCompound("Multipliers");
            for (WholesaleItem w : sm.wholesaleCatalog) {
                if (multTag.contains(w.id)) {
                    w.currentMultiplier = multTag.getDouble(w.id);
                }
            }
        }

        return sm;
    }
}

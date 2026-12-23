package com.sammwy.retrocraftcinebloco.crypto;

import com.sammwy.retrocraftcinebloco.crypto.CryptoModels.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.*;

/**
 * MiningHardwareBridge: Physical Data Center Engine connecting Server Racks & Computers
 * across Overworld, Nether, and The End with real Thermal Physics, Cooling detection,
 * FE Power consumption, Hardware Wear/Maintenance, Overclocking, and ASIC Chips.
 */
public final class MiningHardwareBridge {

    public static final String ADV_ELEC_NS = "light_bulb_addon_create_crafts_and__addions";
    private static final String RACK_BE_CLASS = "de.nightstudio.light_bulb_addon_create_crafts_and__addions.blockentity.ServerRackBlockEntity";
    private static final String COMP_BE_CLASS = "de.nightstudio.light_bulb_addon_create_crafts_and__addions.blockentity.ComputerBlockEntity";

    private static Class<?> serverRackBeClass;
    private static Class<?> computerBeClass;
    private static Method rackIsOnlineMethod;
    private static Method rackGetItemsMethod;
    private static Method deviceIsPoweredMethod;
    private static Method compGetHardwareMethod;
    private static boolean reflectionInitialized = false;

    private MiningHardwareBridge() {}

    private static void ensureReflection() {
        if (reflectionInitialized) return;
        reflectionInitialized = true;
        try {
            serverRackBeClass = Class.forName(RACK_BE_CLASS);
            rackIsOnlineMethod = serverRackBeClass.getMethod("isOnline");
            rackGetItemsMethod = serverRackBeClass.getMethod("getItems");
            deviceIsPoweredMethod = serverRackBeClass.getMethod("isPowered");
        } catch (Throwable ignored) {}
        try {
            computerBeClass = Class.forName(COMP_BE_CLASS);
            compGetHardwareMethod = computerBeClass.getMethod("getHardware");
            if (deviceIsPoweredMethod == null) {
                deviceIsPoweredMethod = computerBeClass.getMethod("isPowered");
            }
        } catch (Throwable ignored) {}
    }

    public static String dimensionId(Level level) {
        return level != null ? level.dimension().location().toString() : "minecraft:overworld";
    }

    public static BlockEntity resolveMiningBlockEntity(Level level, BlockPos pos) {
        if (level == null || pos == null) return null;
        ensureReflection();

        BlockEntity be = level.getBlockEntity(pos);
        if (isMiningDevice(be)) return be;
        BlockEntity below = level.getBlockEntity(pos.below());
        if (isMiningDevice(below)) return below;
        return null;
    }

    public static boolean isMiningDevice(BlockEntity be) {
        if (be == null) return false;
        ensureReflection();
        if (serverRackBeClass != null && serverRackBeClass.isInstance(be)) return true;
        if (computerBeClass != null && computerBeClass.isInstance(be)) return true;

        BlockState state = be.getBlockState();
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (key != null && ADV_ELEC_NS.equals(key.getNamespace())) {
            String path = key.getPath();
            return "server_rack".equals(path) || "computer".equals(path);
        }
        return false;
    }

    /**
     * Handles physical right-click interaction on a Server Rack or Computer:
     * - Links the rig (including its dimension) to the player's HashNet account.
     * - Installs ASIC Quantum Chips (from VIP Vault), GPUs, or CPUs.
     * - Allows physical field maintenance with Copper Ingot or Redstone (+25% health).
     * - Shift + empty hand shows full telemetry in action bar.
     */
    public static boolean onRightClickMiningBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos clickedPos = event.getPos();
        Player player = event.getEntity();
        if (player == null) return false;

        BlockEntity be = resolveMiningBlockEntity(level, clickedPos);
        if (be == null) return false;

        BlockPos masterPos = be.getBlockPos();
        String dim = dimensionId(level);
        RigKey rigKey = new RigKey(dim, masterPos);
        ItemStack held = event.getItemStack();
        ResourceLocation heldKey = ForgeRegistries.ITEMS.getKey(held.getItem());
        String itemPath = (heldKey != null) ? heldKey.getPath() : "";

        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            CryptoEngine engine = CryptoEngine.get();
            Set<RigKey> myRacks = engine.getPlayerRacksMap().get(sp.getUUID());
            boolean alreadyMine = myRacks != null && myRacks.contains(rigKey);
            if (!alreadyMine) {
                engine.registerRack(sp.getUUID(), dim, masterPos);
                sp.displayClientMessage(Component.literal("§a[HashNet] §fRig vinculado a PeraTrade §7("
                        + masterPos.getX() + ", " + masterPos.getY() + ", " + masterPos.getZ() + ")"), true);
            }

            // 1. Install VIP Quantum ASIC Chip (up to 4 per rack)
            if (held.hasTag() && held.getTag().getBoolean("HashNetAsicChip")) {
                RigState state = engine.getOrCreateRigState(rigKey);
                if (state.asicChips < 4) {
                    state.asicChips++;
                    if (!sp.isCreative()) held.shrink(1);
                    engine.setDirty();
                    level.playSound(null, masterPos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.7f, 1.5f);
                    sp.displayClientMessage(Component.literal("§b[HashNet] §fChip ASIC Cuantico instalado ("
                            + state.asicChips + "/4) §a+85 MH/s permanente."), false);
                    engine.syncToPlayer(sp);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    event.setCanceled(true);
                    return true;
                } else {
                    sp.displayClientMessage(Component.literal("§e[HashNet] Este rack ya tiene el maximo de 4 Chips ASIC."), false);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    event.setCanceled(true);
                    return true;
                }
            }

            // 2. Physical field repair with Copper Ingot or Redstone
            if (held.is(Items.COPPER_INGOT) || held.is(Items.REDSTONE)) {
                RigState state = engine.getOrCreateRigState(rigKey);
                if (state.healthPct < 99.0) {
                    state.healthPct = Math.min(100.0, state.healthPct + 25.0);
                    state.temperatureC = Math.max(22.0, state.temperatureC - 8.0);
                    if (!sp.isCreative()) held.shrink(1);
                    engine.setDirty();
                    level.playSound(null, masterPos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.45f, 1.5f);
                    sp.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                            "§a[HashNet] §fMantenimiento aplicado. Integridad del rack: §a%.0f%%", state.healthPct)), true);
                    engine.syncToPlayer(sp);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    event.setCanceled(true);
                    return true;
                }
            }

            // 3. Install GPU or CPU into Server Blades
            boolean isGpu = "gpu".equals(itemPath);
            boolean isCpu = "cpu".equals(itemPath) || "circuit_board_processor".equals(itemPath);
            if ((isGpu || isCpu) && serverRackBeClass != null && serverRackBeClass.isInstance(be)) {
                if (tryInstallUpgradeIntoRack(be, held, isGpu, sp)) {
                    level.playSound(null, masterPos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.55f, 1.6f);
                    engine.syncToPlayer(sp);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    event.setCanceled(true);
                    return true;
                }
            }

            // 4. Shift + Empty hand: Full Live Telemetry
            if (player.isShiftKeyDown() && held.isEmpty()) {
                RigState state = engine.getOrCreateRigState(rigKey);
                PlayerResearch research = engine.getResearch(sp.getUUID());
                RigInfo info = evaluateRig(level, be, rigKey, state, research, false);
                sp.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                        "§b[HashNet] %s §7| §f%.1f MH/s §7| §e%.0f C (%s) §7| §aSalud %.0f%% §7| %d FE/t",
                        info.statusLabel, info.hashRateMhs, info.temperatureC, info.coolingLabel, info.healthPct, info.powerDrawFe)), true);
                engine.syncToPlayer(sp);
            }
        }

        return false;
    }

    private static boolean tryInstallUpgradeIntoRack(BlockEntity rackBe, ItemStack held, boolean isGpu, ServerPlayer player) {
        try {
            Object handlerObj = rackGetItemsMethod.invoke(rackBe);
            if (handlerObj instanceof IItemHandler itemHandler) {
                int slots = itemHandler.getSlots();
                for (int i = 0; i < slots; i++) {
                    ItemStack blade = itemHandler.getStackInSlot(i);
                    if (blade.isEmpty()) continue;

                    CompoundTag tag = blade.getOrCreateTag();
                    if (isGpu) {
                        int gpus = tag.getInt("HashNetGPUs");
                        if (gpus < 4) {
                            tag.putInt("HashNetGPUs", gpus + 1);
                            if (!player.isCreative()) held.shrink(1);
                            rackBe.setChanged();
                            player.displayClientMessage(Component.literal("§a[HashNet] §fGPU instalada en Bahia #" + (i + 1)
                                    + " §7(" + (gpus + 1) + "/4 GPUs) §a+30 MH/s."), false);
                            return true;
                        }
                    } else {
                        int cpus = tag.getInt("HashNetCPUs");
                        if (cpus < 2) {
                            tag.putInt("HashNetCPUs", cpus + 1);
                            if (!player.isCreative()) held.shrink(1);
                            rackBe.setChanged();
                            player.displayClientMessage(Component.literal("§b[HashNet] §fProcesador instalado en Bahia #" + (i + 1)
                                    + " §7(" + (cpus + 1) + "/2 CPUs) §b+20% eficiencia."), false);
                            return true;
                        }
                    }
                }
                player.displayClientMessage(Component.literal("§e[HashNet] Inserta un Servidor Blade ('server') primero o todas las bahias estan al maximo."), false);
            }
        } catch (Throwable ignored) {}
        return false;
    }

    // =========================================================================
    // PHYSICAL COOLING & REAL FE POWER DRAIN
    // =========================================================================

    private static record CoolingScan(double coolingBonusC, String label) {}

    private static CoolingScan scanCooling(Level level, BlockPos center) {
        double cooling = 0.0;
        int blueIce = 0;
        int packedIce = 0;
        int fans = 0;
        int water = 0;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && (dy == 0 || dy == 1) && dz == 0) continue;
                    BlockPos p = center.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(p);
                    Block b = st.getBlock();
                    if (b == Blocks.BLUE_ICE) {
                        blueIce++;
                        cooling += 14.0;
                    } else if (b == Blocks.PACKED_ICE) {
                        packedIce++;
                        cooling += 9.0;
                    } else if (b == Blocks.ICE || b == Blocks.SNOW_BLOCK || b == Blocks.POWDER_SNOW) {
                        cooling += 4.5;
                    } else if (b == Blocks.WATER) {
                        water++;
                        cooling += 5.0;
                    } else {
                        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(b);
                        if (id != null) {
                            String path = id.getPath();
                            if (path.contains("fan") || path.contains("ventilation_duct") || path.contains("cooler") || path.contains("air_conditioner")) {
                                fans++;
                                cooling += 11.0;
                            }
                        }
                    }
                }
            }
        }

        cooling = Math.min(62.0, cooling);
        String label;
        if (cooling >= 40.0 || (blueIce >= 2 && fans >= 1)) {
            label = "Criogenico";
        } else if (blueIce > 0 || packedIce > 0) {
            label = "Hielo";
        } else if (fans > 0 && water > 0) {
            label = "Liquido+Aire";
        } else if (fans > 0) {
            label = "Ventilado";
        } else if (water > 0) {
            label = "Hidrico";
        } else {
            label = "Ambiente";
        }
        return new CoolingScan(cooling, label);
    }

    private static double ambientTempForDimension(String dim) {
        if (dim.contains("nether")) return 68.0;
        if (dim.contains("end")) return 14.0;
        return 24.0;
    }

    private static boolean checkDeviceOnline(BlockEntity be) {
        if (be == null) return false;
        try {
            if (serverRackBeClass != null && serverRackBeClass.isInstance(be) && rackIsOnlineMethod != null) {
                Object res = rackIsOnlineMethod.invoke(be);
                if (res instanceof Boolean b && b) return true;
            }
            if (deviceIsPoweredMethod != null && deviceIsPoweredMethod.getDeclaringClass().isInstance(be)) {
                Object res = deviceIsPoweredMethod.invoke(be);
                if (res instanceof Boolean b && b) return true;
            }
        } catch (Throwable ignored) {}

        Optional<IEnergyStorage> cap = be.getCapability(ForgeCapabilities.ENERGY).resolve();
        if (cap.isPresent() && cap.get().getEnergyStored() > 0) {
            return true;
        }
        return be.getLevel() != null && be.getLevel().hasNeighborSignal(be.getBlockPos());
    }

    /**
     * Attempts to physically drain Forge Energy from the rig or adjacent FE storage blocks
     * (Create Additions accumulators / wires) proportionally to its real FE/t draw.
     */
    private static void drainRealFe(Level level, BlockEntity be, int fePerTick) {
        if (level == null || be == null || fePerTick <= 0) return;
        int remaining = fePerTick * 20; // Balanced real drain per 5-second window (20% scale so single accumulators remain viable early)

        Optional<IEnergyStorage> selfCap = be.getCapability(ForgeCapabilities.ENERGY).resolve();
        if (selfCap.isPresent() && selfCap.get().canExtract()) {
            remaining -= selfCap.get().extractEnergy(remaining, false);
        }
        if (remaining <= 0) return;

        BlockPos base = be.getBlockPos();
        for (int yOff = 0; yOff <= 1 && remaining > 0; yOff++) {
            BlockPos cur = base.above(yOff);
            for (Direction dir : Direction.values()) {
                if (remaining <= 0) break;
                BlockEntity adj = level.getBlockEntity(cur.relative(dir));
                if (adj == null || adj == be) continue;
                Optional<IEnergyStorage> cap = adj.getCapability(ForgeCapabilities.ENERGY, dir.getOpposite()).resolve();
                if (cap.isPresent() && cap.get().canExtract()) {
                    remaining -= cap.get().extractEnergy(remaining, false);
                }
            }
        }
    }

    // =========================================================================
    // FULL RIG EVALUATION & SIMULATION TICK
    // =========================================================================

    public static RigInfo evaluateRig(Level level, BlockEntity be, RigKey key, RigState state, PlayerResearch research, boolean simulateStep) {
        ensureReflection();
        BlockPos pos = be.getBlockPos();
        String dim = key.dimension;
        boolean powered = checkDeviceOnline(be);

        int blades = 0;
        int gpus = 0;
        int cpus = 0;
        int asics = state.asicChips;
        double baseHash = 0.0;
        double baseFe = 0.0;

        try {
            if (serverRackBeClass != null && serverRackBeClass.isInstance(be)) {
                Object handlerObj = rackGetItemsMethod.invoke(be);
                if (handlerObj instanceof IItemHandler handler) {
                    for (int i = 0; i < handler.getSlots(); i++) {
                        ItemStack stack = handler.getStackInSlot(i);
                        if (!stack.isEmpty()) {
                            blades++;
                            CompoundTag tag = stack.getTag();
                            int bladeGpus = tag != null ? tag.getInt("HashNetGPUs") : 0;
                            int bladeCpus = tag != null ? tag.getInt("HashNetCPUs") : 0;
                            gpus += bladeGpus;
                            cpus += bladeCpus;

                            double bladeHash = 22.0 + (bladeGpus * 30.0);
                            if (bladeCpus > 0) {
                                bladeHash *= (1.0 + bladeCpus * 0.20);
                            }
                            baseHash += bladeHash;
                            baseFe += 60.0 + (bladeGpus * 45.0) + (bladeCpus * 15.0);
                        }
                    }
                }
            } else if (computerBeClass != null && computerBeClass.isInstance(be)) {
                blades = 1;
                Object handlerObj = compGetHardwareMethod.invoke(be);
                if (handlerObj instanceof IItemHandler handler) {
                    for (int i = 0; i < handler.getSlots(); i++) {
                        ItemStack stack = handler.getStackInSlot(i);
                        if (!stack.isEmpty()) {
                            ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
                            String path = id != null ? id.getPath() : "";
                            if (path.contains("gpu")) gpus += stack.getCount();
                            else if (path.contains("cpu") || path.contains("processor")) cpus += stack.getCount();
                        }
                    }
                }
                baseHash = 12.0 + (gpus * 25.0) + (cpus * 10.0);
                baseFe = 40.0 + (gpus * 35.0) + (cpus * 15.0);
            }
        } catch (Throwable ignored) {}

        // Add installed VIP Quantum ASIC Chips
        if (asics > 0) {
            baseHash += asics * 85.0;
            baseFe += asics * 110.0;
        }

        // Apply R&D Research multipliers
        int hashLvl = research != null ? research.level(ResearchBranch.HASH_ALGORITHM) : 0;
        int pwrLvl = research != null ? research.level(ResearchBranch.POWER_EFFICIENCY) : 0;
        int thermLvl = research != null ? research.level(ResearchBranch.THERMAL_CONTROL) : 0;
        int dimLvl = research != null ? research.level(ResearchBranch.MULTIDIM_MINING) : 0;

        baseHash *= (1.0 + hashLvl * 0.18);
        if (dimLvl >= 5) {
            baseHash *= 1.20;
        }

        double feMult = Math.max(0.35, 1.0 - pwrLvl * 0.12);
        if (state.overclock) {
            baseHash *= 1.65;
            feMult *= 1.90;
        }
        int finalFe = (int) Math.round(baseFe * feMult);

        // Scan surrounding physical cooling blocks
        CoolingScan cooling = scanCooling(level, pos);
        double effectiveCooling = cooling.coolingBonusC() * (1.0 + thermLvl * 0.12);
        double ambient = ambientTempForDimension(dim);

        double heatGen = 0.0;
        if (powered && blades > 0 && state.healthPct > 0.5) {
            heatGen = 12.0 + (blades * 4.2) + (gpus * 2.6) + (asics * 7.5) + (state.overclock ? 24.0 : 0.0);
        }
        double targetTemp = Math.max(8.0, Math.min(115.0, ambient + heatGen - effectiveCooling));

        if (simulateStep) {
            // Smooth thermal inertia
            state.temperatureC += (targetTemp - state.temperatureC) * 0.25;
            if (powered && blades > 0 && state.healthPct > 0.0) {
                drainRealFe(level, be, finalFe);
                double wearReduction = Math.max(0.25, 1.0 - thermLvl * 0.15);
                double baseWear = 0.07; // Slow realistic wear (~11h normal uptime)
                double throttleLimit = 80.0 + (thermLvl * 6.0);
                if (state.temperatureC > throttleLimit) {
                    baseWear = 0.38;
                } else if (state.overclock && state.temperatureC > 55.0) {
                    baseWear = 0.20;
                }
                state.healthPct = Math.max(0.0, state.healthPct - (baseWear * wearReduction));
            }
        }

        // Check dimension research unlock requirement
        boolean dimLocked = (dim.contains("nether") && dimLvl < 1) || (dim.contains("end") && dimLvl < 3);

        double throttleStart = 80.0 + (thermLvl * 6.0);
        double shutdownTemp = 102.0 + (thermLvl * 5.0);

        boolean active = powered && blades > 0 && !dimLocked && state.healthPct > 1.0 && state.temperatureC < shutdownTemp;
        double effectiveHash = active ? baseHash : 0.0;
        String statusLabel;

        if (!powered) {
            statusLabel = "SIN FE";
        } else if (blades == 0) {
            statusLabel = "VACIO";
        } else if (dimLocked) {
            statusLabel = "BLOQ. I+D";
        } else if (state.healthPct <= 1.0) {
            statusLabel = "DANADO";
        } else if (state.temperatureC >= shutdownTemp) {
            statusLabel = "SOBRECALOR";
        } else {
            // Apply health efficiency curve & thermal throttling
            double healthMult = 0.35 + 0.65 * (state.healthPct / 100.0);
            effectiveHash *= healthMult;

            if (state.temperatureC > throttleStart) {
                double excess = (state.temperatureC - throttleStart) / Math.max(1.0, shutdownTemp - throttleStart);
                effectiveHash *= Math.max(0.35, 1.0 - excess * 0.65);
                statusLabel = "THROTTLE";
            } else if (state.overclock) {
                statusLabel = "OVERCLOCK";
            } else {
                statusLabel = "ACTIVO";
            }
        }

        return new RigInfo(
                pos, dim, active,
                blades, gpus, cpus, asics,
                effectiveHash, powered ? finalFe : 0,
                state.temperatureC, state.healthPct, state.overclock,
                cooling.label(), statusLabel
        );
    }

    /**
     * Periodically evaluates all registered player rigs across ALL dimensions,
     * simulates thermal physics & FE draw, advances the global PoW blockchain,
     * and distributes PERA (Overworld), NETH (Nether), and QBIT (The End).
     */
    public static void tickMiningRacks(MinecraftServer server, CryptoEngine engine) {
        if (server == null || engine == null) return;

        Map<String, ServerLevel> levelMap = new HashMap<>();
        for (ServerLevel lvl : server.getAllLevels()) {
            levelMap.put(lvl.dimension().location().toString(), lvl);
        }

        double totalServerHashrate = 60.0;
        Map<UUID, List<RigInfo>> evaluatedRigs = new HashMap<>();
        Map<UUID, Double> playerPeraHash = new HashMap<>();
        Map<UUID, Double> playerNethHash = new HashMap<>();
        Map<UUID, Double> playerQbitHash = new HashMap<>();
        Map<UUID, Double> blockWindowHashes = new HashMap<>();

        for (Map.Entry<UUID, Set<RigKey>> entry : engine.getPlayerRacksMap().entrySet()) {
            UUID playerId = entry.getKey();
            PlayerResearch research = engine.getResearch(playerId);
            Set<RigKey> keys = entry.getValue();
            List<RigInfo> validRigs = new ArrayList<>();

            double hPera = 0.0;
            double hNeth = 0.0;
            double hQbit = 0.0;

            Iterator<RigKey> it = keys.iterator();
            while (it.hasNext()) {
                RigKey key = it.next();
                ServerLevel lvl = levelMap.get(key.dimension);
                if (lvl == null || !lvl.isLoaded(key.pos)) {
                    // Keep persisted state visible offline when chunk is unloaded
                    RigState st = engine.getOrCreateRigState(key);
                    validRigs.add(new RigInfo(key.pos, key.dimension, false, 0, 0, 0, st.asicChips,
                            0.0, 0, st.temperatureC, st.healthPct, st.overclock, "Descargado", "CHUNK OFF"));
                    continue;
                }

                BlockEntity be = lvl.getBlockEntity(key.pos);
                if (!isMiningDevice(be)) {
                    it.remove();
                    engine.unregisterRack(key);
                    continue;
                }

                RigState st = engine.getOrCreateRigState(key);
                RigInfo info = evaluateRig(lvl, be, key, st, research, true);
                validRigs.add(info);

                if (info.online && info.hashRateMhs > 0.01) {
                    totalServerHashrate += info.hashRateMhs;
                    if (key.dimension.contains("nether")) {
                        double mult = research.level(ResearchBranch.MULTIDIM_MINING) >= 2 ? 1.30 : 1.0;
                        hNeth += info.hashRateMhs * mult;
                    } else if (key.dimension.contains("end")) {
                        double mult = research.level(ResearchBranch.MULTIDIM_MINING) >= 4 ? 1.35 : 1.0;
                        hQbit += info.hashRateMhs * mult;
                    } else {
                        hPera += info.hashRateMhs;
                    }
                    blockWindowHashes.merge(playerId, info.hashRateMhs, Double::sum);
                }
            }

            evaluatedRigs.put(playerId, validRigs);
            playerPeraHash.put(playerId, hPera);
            playerNethHash.put(playerId, hNeth);
            playerQbitHash.put(playerId, hQbit);
        }

        double difficulty = Math.max(1.0, totalServerHashrate / 120.0);
        engine.setGlobalMiningMetrics(totalServerHashrate, difficulty);

        // Advance the shared server Blockchain & trigger Block Rewards / Halvings
        engine.recordBlockWork(server, blockWindowHashes);

        // Slow, meaningful base trickle per 5-second window (major payouts come from Block Rewards + scaling)
        double peraBaseWindow = 0.00055;
        double nethBaseWindow = 0.00090;
        double qbitBaseWindow = 0.00028;

        for (Map.Entry<UUID, List<RigInfo>> entry : evaluatedRigs.entrySet()) {
            UUID uid = entry.getKey();
            double pH = playerPeraHash.getOrDefault(uid, 0.0);
            double nH = playerNethHash.getOrDefault(uid, 0.0);
            double qH = playerQbitHash.getOrDefault(uid, 0.0);

            double dPera = pH > 0.01 ? (pH / Math.max(110.0, totalServerHashrate)) * peraBaseWindow : 0.0;
            double dNeth = nH > 0.01 ? (nH / Math.max(110.0, totalServerHashrate)) * nethBaseWindow : 0.0;
            double dQbit = qH > 0.01 ? (qH / Math.max(110.0, totalServerHashrate)) * qbitBaseWindow : 0.0;

            engine.updatePlayerRigCache(uid, entry.getValue(), dPera, dNeth, dQbit);
        }
    }
}

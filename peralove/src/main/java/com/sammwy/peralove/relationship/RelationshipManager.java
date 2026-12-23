package com.sammwy.peralove.relationship;

import com.sammwy.peralove.network.PeraLoveNetworking;
import com.sammwy.peralove.network.SyncProfilesPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class RelationshipManager {

    private static final RelationshipManager INSTANCE = new RelationshipManager();

    public static RelationshipManager get() {
        return INSTANCE;
    }

    private final Map<String, NpcProfile> profiles = new ConcurrentHashMap<>();

    private RelationshipManager() {
        seedInitialProfiles();
    }

    private void seedInitialProfiles() {
        // --- 8 Arquetipos Japoneses de Mujeres (Personalidades "Dere") con Skins HD ---
        NpcProfile chiyo = new NpcProfile("npc_chiyo", "Chiyo", "Akane", 20, "Femenino", Archetype.ALCHEMIST, PersonalityTrait.SARCASM, DereType.TSUNDERE, "Torre Carmesí", "¡B-Baka! No es como si me interesara conocer a nadie por esta app tonta... ¡solo estoy probando la red de PeraOS! 🧪🎀");
        chiyo.skinTexture = "chiyo_tsundere";
        addSeed(chiyo, "#Tsundere", "#Pociones", "#Nether", "#Orgullo");

        NpcProfile kira = new NpcProfile("npc_kira", "Kira", "Kurogane", 21, "Femenino", Archetype.WARRIOR, PersonalityTrait.ROMANTIC, DereType.YANDERE, "Bosque de Sombras", "Soy una espadachina tranquila... hasta que alguien se atreve a mirar a la persona que amo. Te cuidaré por toda la eternidad ❤️🔪");
        kira.skinTexture = "kira_yandere";
        addSeed(kira, "#Yandere", "#Espadas", "#Devoción", "#LealtadEterna");

        NpcProfile yuki = new NpcProfile("npc_yuki", "Yuki", "Fuyukawa", 22, "Femenino", Archetype.SCHOLAR, PersonalityTrait.SERIOUS, DereType.KUUDERE, "Observatorio Glacial", "Estudio física de redstone y astronomía. Mis emociones son estables, salvo cuando una persona específica me escribe ❄️📖");
        yuki.skinTexture = "yuki_kuudere";
        addSeed(yuki, "#Kuudere", "#Astronomía", "#Ciencia", "#Redstone");

        NpcProfile hana = new NpcProfile("npc_hana", "Hana", "Minami", 19, "Femenino", Archetype.FARMER, PersonalityTrait.SHY, DereType.DANDERE, "Vivero Floreciente", "H-hola... m-me da mucha vergüenza escribir por aquí... pero me gustan mucho las flores y preparar té de cerezo... 🌸🍵");
        hana.skinTexture = "hana_dandere";
        addSeed(hana, "#Dandere", "#Flores", "#Té", "#Timidez");

        NpcProfile aoi = new NpcProfile("npc_aoi", "Aoi", "Hinata", 21, "Femenino", Archetype.BARD, PersonalityTrait.ROMANTIC, DereType.DEREDERE, "Plaza Central", "¡Hoooola! ¡Soy cantante y amo componer melodías alegres! ¡Contigo quiero cantar a todo pulmón bajo las estrellas! ✨🎵");
        aoi.skinTexture = "aoi_deredere";
        addSeed(aoi, "#Deredere", "#Música", "#Alegría", "#Energía");

        NpcProfile scarlett = new NpcProfile("npc_scarlett", "Scarlett", "Von Rosen", 23, "Femenino", Archetype.MERCHANT, PersonalityTrait.AMBITIOUS, DereType.HIMEDERE, "Mansión Real", "¿Crees tener lo necesario para cortejar a la heredera más refinada? Ohohoho~ Ven en corcel blanco y lo pensaré 👑💎");
        scarlett.skinTexture = "scarlett_himedere";
        addSeed(scarlett, "#Himedere", "#Princesa", "#Lujo", "#PeraPay");

        NpcProfile mio = new NpcProfile("npc_mio", "Mio", "Hoshizora", 20, "Femenino", Archetype.MINER, PersonalityTrait.WITTY, DereType.BAKADERE, "Cueva Escondida", "¡Holis! Ayer me caí en un río subterráneo buscando amatistas, ¡pero miren qué lindo brillan! ¡Seamos amigos! 🐾💎");
        mio.skinTexture = "mio_bakadere";
        addSeed(mio, "#Bakadere", "#Torpe", "#Ternura", "#Diamantes");

        NpcProfile raven = new NpcProfile("npc_raven", "Raven", "Nightshade", 22, "Femenino", Archetype.BLACKSMITH, PersonalityTrait.ADVENTUROUS, DereType.MAYADERE, "Guarida Oculta", "Antes eras mi objetivo de recompensa... pero supongo que es más divertido acompañarte. No me hagas arrepentirme 🗡️🔥");
        raven.skinTexture = "raven_mayadere";
        addSeed(raven, "#Mayadere", "#Peligro", "#Rival", "#Netherite");

        // --- Perfiles Clásicos del Servidor ---
        addSeed(new NpcProfile("npc_elena", "Elena", "Vane", 22, "Femenino", Archetype.ALCHEMIST, PersonalityTrait.ROMANTIC, DereType.NONE, "Aldea Magnolia", "Buscando a alguien que no le tema al Nether y valore una buena poción dulce 🧪✨"),
                "#Pociones", "#Nether", "#Música", "#Gatos");

        addSeed(new NpcProfile("npc_ronald", "Ronald", "Ironheart", 25, "Masculino", Archetype.WARRIOR, PersonalityTrait.ADVENTUROUS, DereType.NONE, "Fuerte del Valle", "Campeón local de torneos de espada. Busco compañero/a para cazar dragones ⚔️"),
                "#Combate", "#Mazmorras", "#Torneos", "#Aventura");

        addSeed(new NpcProfile("npc_sarah", "Sarah", "Miller", 21, "Femenino", Archetype.FARMER, PersonalityTrait.NURTURING, DereType.NONE, "Campos Dorados", "Amo hornear tartas de calabaza, cuidar abejas y ver el atardecer en el campo 🌾🥧"),
                "#Cocina", "#Flores", "#Abejas", "#Tranquilidad");

        addSeed(new NpcProfile("npc_lucas", "Lucas", "Cobalt", 24, "Masculino", Archetype.MINER, PersonalityTrait.WITTY, DereType.NONE, "Cavernas Profundas", "Si buscas diamantes o alguien que te haga reír en la oscuridad de una mina, desliza a la derecha ⛏️💎"),
                "#Diamantes", "#Exploración", "#Bromas", "#Redstone");

        addSeed(new NpcProfile("npc_maeve", "Maeve", "Lyrical", 23, "Femenino", Archetype.BARD, PersonalityTrait.ROMANTIC, DereType.NONE, "Taberna del Puerto", "Compongo baladas románticas en la guitarra acústica y colecciono discos de vinilo raros 🎵📜"),
                "#Música", "#Poesía", "#Vinilos", "#Atardeceres");

        addSeed(new NpcProfile("npc_finn", "Finn", "Anvil", 26, "Masculino", Archetype.BLACKSMITH, PersonalityTrait.SERIOUS, DereType.NONE, "Forja Imperial", "Forjador de armaduras de netherite. Poco hablador al inicio, pero leal hasta el final 🔨🛡️"),
                "#Herrería", "#Netherite", "#Lealtad", "#Construcción");

        addSeed(new NpcProfile("npc_victoria", "Victoria", "Sterling", 24, "Femenino", Archetype.MERCHANT, PersonalityTrait.AMBITIOUS, DereType.NONE, "Bazar Central", "Emprendedora y amante del buen gusto. Busco a alguien con ambición y visión de futuro 💰💎"),
                "#Economía", "#PeraPay", "#Moda", "#Éxito");

        addSeed(new NpcProfile("npc_julian", "Julian", "Aethelgard", 25, "Masculino", Archetype.SCHOLAR, PersonalityTrait.SHY, DereType.NONE, "Torre de Archivos", "Paso mis tardes estudiando encantamientos prohibidos y astronomía. Busco buenas conversaciones 📖🌌"),
                "#Libros", "#Encantamientos", "#Estrellas", "#Magia");
    }

    private void addSeed(NpcProfile p, String... tags) {
        for (String t : tags) {
            p.tags.add(t);
        }
        profiles.put(p.id, p);
    }

    public Collection<NpcProfile> getAllProfiles() {
        return Collections.unmodifiableCollection(profiles.values());
    }

    public NpcProfile getProfile(String id) {
        if (id == null) return null;
        return profiles.get(id);
    }

    public NpcProfile getOrCreateVillagerProfile(Villager villager) {
        String id = "villager_" + villager.getUUID().toString().substring(0, 8);
        NpcProfile existing = profiles.get(id);
        if (existing != null) return existing;

        String profName = villager.getVillagerData().getProfession().name().toLowerCase();
        Archetype arc = switch (profName) {
            case "cleric" -> Archetype.ALCHEMIST;
            case "armorer", "weaponsmith", "toolsmith" -> Archetype.BLACKSMITH;
            case "librarian", "cartographer" -> Archetype.SCHOLAR;
            case "butcher", "mason" -> Archetype.MERCHANT;
            case "nitwit" -> Archetype.BARD;
            default -> Archetype.FARMER;
        };

        Random rng = new Random(villager.getUUID().getMostSignificantBits());
        DereType[] deres = DereType.values();
        DereType dere = deres[rng.nextInt(deres.length)];
        PersonalityTrait[] traits = PersonalityTrait.values();
        PersonalityTrait trait = traits[rng.nextInt(traits.length)];

        String[] femaleNames = {"Aoi", "Chiyo", "Hana", "Yuki", "Sakura", "Mio", "Rei", "Akari", "Kira", "Kasumi"};
        String[] maleNames = {"Ren", "Kenji", "Haruto", "Daiki", "Souta", "Kaito", "Shin", "Yuto"};
        boolean isFemale = rng.nextBoolean();
        String name = isFemale ? femaleNames[rng.nextInt(femaleNames.length)] : maleNames[rng.nextInt(maleNames.length)];
        String gender = isFemale ? "Femenino" : "Masculino";
        String bio = (dere != DereType.NONE && !dere.catchphrase.isEmpty()) ? dere.catchphrase : "Aldeano local trabajando en la aldea. ¡Gusto en conocerte!";

        NpcProfile prof = new NpcProfile(id, name, "de la Aldea", 20 + rng.nextInt(8), gender, arc, trait, dere, "Aldea Local", bio);
        prof.tags.add("#Aldeano");
        prof.tags.add("#" + arc.label);
        if (dere != DereType.NONE) {
            prof.tags.add("#" + dere.label);
            prof.skinTexture = switch (dere) {
                case TSUNDERE -> "chiyo_tsundere";
                case YANDERE -> "kira_yandere";
                case KUUDERE -> "yuki_kuudere";
                case DANDERE -> "hana_dandere";
                case DEREDERE -> "aoi_deredere";
                case HIMEDERE -> "scarlett_himedere";
                case BAKADERE -> "mio_bakadere";
                case MAYADERE -> "raven_mayadere";
                default -> "";
            };
        }
        profiles.put(id, prof);
        return prof;
    }

    public List<NpcProfile> getUnmatchedDeck() {
        List<NpcProfile> list = new ArrayList<>();
        for (NpcProfile p : profiles.values()) {
            if (!p.matched && !p.passedByPlayer) {
                list.add(p);
            }
        }
        return list;
    }

    public List<NpcProfile> getMatchedProfiles() {
        List<NpcProfile> list = new ArrayList<>();
        for (NpcProfile p : profiles.values()) {
            if (p.matched) {
                list.add(p);
            }
        }
        list.sort((a, b) -> Integer.compare(b.affection, a.affection));
        return list;
    }

    public boolean swipeRight(ServerPlayer player, String npcId) {
        NpcProfile npc = profiles.get(npcId);
        if (npc == null) return false;

        npc.likedByPlayer = true;
        // High match probability on Tinder
        boolean isMatch = true;
        npc.matched = isMatch;
        npc.addAffection(15);
        npc.addMemory("¡Hicieron Match en PeraMatch!");

        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.4f);
        player.displayClientMessage(Component.literal("§d🔥 [PeraMatch] §a¡IT'S A MATCH! §fHiciste match con §b" + npc.getFullName() + " §7(Ahora pueden chatear)"), false);

        saveData(player.serverLevel());
        syncToPlayer(player);
        return true;
    }

    public boolean superLike(ServerPlayer player, String npcId) {
        NpcProfile npc = profiles.get(npcId);
        if (npc == null) return false;

        npc.likedByPlayer = true;
        npc.matched = true;
        npc.addAffection(25);
        npc.addMemory("Le diste un ⭐ SuperLike en PeraMatch");

        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.2f);
        player.displayClientMessage(Component.literal("§9⭐ [PeraMatch] §b¡SuperLike enviado a " + npc.getFullName() + "! §a¡Match instantáneo!"), false);

        saveData(player.serverLevel());
        syncToPlayer(player);
        return true;
    }

    public boolean swipeLeft(ServerPlayer player, String npcId) {
        NpcProfile npc = profiles.get(npcId);
        if (npc == null) return false;

        npc.passedByPlayer = true;
        saveData(player.serverLevel());
        syncToPlayer(player);
        return true;
    }

    public boolean giveGift(ServerPlayer player, String npcId, String giftName, int affectionBonus) {
        NpcProfile npc = profiles.get(npcId);
        if (npc == null) return false;

        npc.addAffection(affectionBonus);
        npc.addMemory("Le regalaste " + giftName + " (+ " + affectionBonus + " afecto)");

        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.PLAYERS, 1.0f, 1.8f);
        player.displayClientMessage(Component.literal("§d🎁 [PeraLove] §aEntregaste §f" + giftName + " §aa §b" + npc.getFullName() + " §7(+ " + affectionBonus + "❤️ Afecto)"), false);

        saveData(player.serverLevel());
        syncToPlayer(player);
        return true;
    }

    public boolean proposeMarriage(ServerPlayer player, String npcId) {
        NpcProfile npc = profiles.get(npcId);
        if (npc == null) return false;

        if (npc.affection >= 85) {
            npc.affection = 100;
            npc.addMemory("¡Aceptó tu propuesta de matrimonio con el anillo nupcial!");

            player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
            player.serverLevel().getServer().getPlayerList().broadcastSystemMessage(
                    Component.literal("§6💍 [PeraLove BODA] §a¡@" + player.getGameProfile().getName() + " §fse ha comprometido en matrimonio con §d" + npc.getFullName() + "§a! 🎉"), false
            );

            saveData(player.serverLevel());
            syncToPlayer(player);
            return true;
        } else {
            player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0f, 1.0f);
            player.displayClientMessage(Component.literal("§c💔 [PeraLove] " + npc.name + ": \"Aún es muy pronto... Necesitamos conocernos más (Afecto: " + npc.affection + "/85)\""), false);
            return false;
        }
    }

    public void syncToPlayer(ServerPlayer player) {
        if (player == null) return;
        List<NpcProfile> all = new ArrayList<>(profiles.values());
        PeraLoveNetworking.sendToPlayer(new SyncProfilesPacket(all), player);
    }

    // --- SavedData Storage ---
    public static class RelationshipDataStorage extends SavedData {
        public static final String DATA_NAME = "peralove_relationships";

        public static RelationshipDataStorage load(CompoundTag tag) {
            RelationshipDataStorage storage = new RelationshipDataStorage();
            if (tag.contains("Profiles", Tag.TAG_LIST)) {
                ListTag pList = tag.getList("Profiles", Tag.TAG_COMPOUND);
                for (int i = 0; i < pList.size(); i++) {
                    NpcProfile p = NpcProfile.fromNbt(pList.getCompound(i));
                    RelationshipManager.get().profiles.put(p.id, p);
                }
            }
            return storage;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag pList = new ListTag();
            for (NpcProfile p : RelationshipManager.get().profiles.values()) {
                pList.add(p.toNbt());
            }
            tag.put("Profiles", pList);
            return tag;
        }
    }

    public void saveData(ServerLevel level) {
        RelationshipDataStorage storage = level.getDataStorage().computeIfAbsent(
                RelationshipDataStorage::load,
                RelationshipDataStorage::new,
                RelationshipDataStorage.DATA_NAME
        );
        storage.setDirty();
    }
}


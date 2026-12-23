package com.sammwy.peralove.client;

import com.sammwy.peralove.relationship.NpcProfile;
import com.sammwy.peralove.social.PlayerSocialStats;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class PeraLoveClientCache {

    private static final List<NpcProfile> profiles = new CopyOnWriteArrayList<>();
    private static PlayerSocialStats myStats = new PlayerSocialStats();

    private PeraLoveClientCache() {}

    public static PlayerSocialStats getMyStats() {
        return myStats;
    }

    public static void setMyStats(PlayerSocialStats stats) {
        if (stats != null) {
            myStats = stats;
        }
    }

    public static List<NpcProfile> getAllProfiles() {
        return Collections.unmodifiableList(profiles);
    }

    public static void setProfiles(List<NpcProfile> list) {
        profiles.clear();
        if (list != null) {
            profiles.addAll(list);
        }
    }

    public static List<NpcProfile> getDeck() {
        List<NpcProfile> deck = new ArrayList<>();
        for (NpcProfile p : profiles) {
            if (!p.matched && !p.passedByPlayer) {
                deck.add(p);
            }
        }
        // Prioritize anime dere archetypes first
        deck.sort((a, b) -> {
            boolean aDere = a.dereType != null && a.dereType != com.sammwy.peralove.relationship.DereType.NONE;
            boolean bDere = b.dereType != null && b.dereType != com.sammwy.peralove.relationship.DereType.NONE;
            if (aDere && !bDere) return -1;
            if (!aDere && bDere) return 1;
            return a.name.compareTo(b.name);
        });
        return deck;
    }

    public static void markPassedLocally(String id) {
        NpcProfile p = getProfile(id);
        if (p != null) {
            p.passedByPlayer = true;
        }
    }

    public static void markMatchedLocally(String id) {
        NpcProfile p = getProfile(id);
        if (p != null) {
            p.matched = true;
            p.likedByPlayer = true;
            p.addAffection(15);
        }
    }

    public static void resetPassed() {
        for (NpcProfile p : profiles) {
            if (!p.matched) {
                p.passedByPlayer = false;
            }
        }
    }

    public static List<NpcProfile> getMatches() {
        List<NpcProfile> matches = new ArrayList<>();
        for (NpcProfile p : profiles) {
            if (p.matched) {
                matches.add(p);
            }
        }
        matches.sort((a, b) -> Integer.compare(b.affection, a.affection));
        return matches;
    }

    public static NpcProfile getProfile(String id) {
        if (id == null) return null;
        for (NpcProfile p : profiles) {
            if (id.equals(p.id)) return p;
        }
        return null;
    }
}


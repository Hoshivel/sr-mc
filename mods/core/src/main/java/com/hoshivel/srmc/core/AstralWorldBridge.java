package com.hoshivel.srmc.core;

import java.util.Locale;

/**
 * Pure Java 8 Minecraft overworld bridge shared across all 9 MC loaders (1.7.10..26.3).
 * Maps Minecraft biomes, computes diorama table buff auras, enforces anti-exploit sync reward
 * validation, and resolves Elemental Wand pulse modes with zero Minecraft or AWT dependencies.
 */
public final class AstralWorldBridge {
    public static final long REWARD_COOLDOWN_MS = 10000L;
    public static final int MAX_NODE_DELTA_PER_SYNC = 1;
    public static final int MAX_STAR_DELTA_PER_SYNC = 3;
    public static final int MIN_REWARD_XP = 12;
    public static final int MAX_REWARD_XP = 35;
    public static final int WAND_COOLDOWN_TICKS = 40;

    public enum AuraType {
        NONE,
        FROST_WARD,
        EMBER_VIGOR,
        VERDANT_MEND,
        TIDAL_SWIFT,
        VOID_SIGHT,
        ASTRAL_HASTE
    }

    public enum WandPulse {
        FROST_RING,
        EMBER_SPARK,
        GALE_LEAP,
        TIDAL_CLEANSE
    }

    public static final class SyncDeltaReward {
        public final int xpPoints;
        public final int rewardTier;
        public final AuraType aura;
        public final boolean valid;

        public SyncDeltaReward(int xpPoints, int rewardTier, AuraType aura, boolean valid) {
            this.xpPoints = xpPoints;
            this.rewardTier = rewardTier;
            this.aura = aura != null ? aura : AuraType.NONE;
            this.valid = valid;
        }
    }

    private AstralWorldBridge() {
    }

    /**
     * Maps a Minecraft biome identifier/display name and climate parameters into one of the
     * 7 AstralWorldState biome projection constants (BIOME_SNOWY..BIOME_VOID_END).
     */
    public static int mapBiome(String biomeIdOrName, float temperature, float rainfall,
                               boolean isNether, boolean isEnd) {
        if (isEnd) {
            return AstralWorldState.BIOME_VOID_END;
        }
        if (isNether) {
            return AstralWorldState.BIOME_VOLCANIC;
        }
        String name = normalizeBiomeName(biomeIdOrName);
        if (!name.isEmpty()) {
            // End / Void / Deep Dark
            if (hasToken(name, "end") || hasToken(name, "sky") || hasToken(name, "void")
                    || hasToken(name, "abyss") || hasToken(name, "chorus") || hasToken(name, "sculk")
                    || containsAny(name, "the_end", "deep_dark", "end_highlands", "end_midlands", "end_barrens")) {
                return AstralWorldState.BIOME_VOID_END;
            }
            // Nether / Volcanic (checked before forest/desert so crimson_forest & soul_sand_valley stay volcanic)
            if (hasToken(name, "hell") || hasToken(name, "nether") || hasToken(name, "ash")
                    || containsAny(name, "basalt", "crimson", "warped", "soul_sand", "magma", "volcan", "lava", "caldera")) {
                return AstralWorldState.BIOME_VOLCANIC;
            }
            // Snowy / Frozen (checked before ocean/forest/mountain so frozen_ocean, snowy_taiga, frozen_peaks stay snowy)
            if (hasToken(name, "ice") || hasToken(name, "frost") || hasToken(name, "tundra")
                    || containsAny(name, "snow", "frozen", "glacier", "icicle", "polar", "cold_taiga")) {
                return AstralWorldState.BIOME_SNOWY;
            }
            // Ocean / Water / Coastal
            if (hasToken(name, "sea") || hasToken(name, "beach") || hasToken(name, "river")
                    || hasToken(name, "reef") || hasToken(name, "atoll") || hasToken(name, "lagoon")
                    || containsAny(name, "ocean", "coral", "coast", "swamp", "mangrove", "marsh")) {
                return AstralWorldState.BIOME_OCEAN;
            }
            // Desert / Arid / Badlands
            if (hasToken(name, "mesa") || hasToken(name, "dune") || hasToken(name, "oasis")
                    || containsAny(name, "desert", "badlands", "savanna", "canyon", "arid", "red_sand", "wasteland")) {
                return AstralWorldState.BIOME_DESERT;
            }
            // Mountain / Alpine / Highlands
            if (hasToken(name, "hill") || hasToken(name, "hills") || hasToken(name, "peak")
                    || hasToken(name, "peaks") || hasToken(name, "cliff") || hasToken(name, "crag")
                    || hasToken(name, "spire") || hasToken(name, "slopes")
                    || containsAny(name, "mountain", "windswept", "highland", "alpine", "stony_shore", "extreme_hills")) {
                return AstralWorldState.BIOME_MOUNTAIN;
            }
            // Forest / Woodland / Lush Plains
            if (hasToken(name, "wood") || hasToken(name, "woods") || hasToken(name, "grove")
                    || hasToken(name, "plains") || hasToken(name, "meadow")
                    || containsAny(name, "forest", "jungle", "taiga", "birch", "oak", "spruce", "cherry", "bamboo", "garden", "mushroom")) {
                return AstralWorldState.BIOME_FOREST;
            }
        }

        // Climate fallback for unknown or modded biome identifiers
        if (temperature <= 0.15f) {
            return AstralWorldState.BIOME_SNOWY;
        }
        if (temperature >= 1.8f && rainfall <= 0.1f) {
            return AstralWorldState.BIOME_VOLCANIC;
        }
        if (temperature >= 1.2f && rainfall <= 0.25f) {
            return AstralWorldState.BIOME_DESERT;
        }
        if (rainfall >= 0.85f) {
            return AstralWorldState.BIOME_OCEAN;
        }
        if (temperature <= 0.35f && rainfall <= 0.4f) {
            return AstralWorldState.BIOME_MOUNTAIN;
        }
        return AstralWorldState.BIOME_FOREST;
    }

    /**
     * Converts a persisted blessingId (0..6) to its corresponding AuraType.
     */
    public static AuraType auraForBlessingId(int blessingId) {
        switch (blessingId) {
            case 1: return AuraType.FROST_WARD;
            case 2: return AuraType.EMBER_VIGOR;
            case 3: return AuraType.VERDANT_MEND;
            case 4: return AuraType.TIDAL_SWIFT;
            case 5: return AuraType.VOID_SIGHT;
            case 6: return AuraType.ASTRAL_HASTE;
            default: return AuraType.NONE;
        }
    }

    /**
     * Determines the dominant elemental affinity of an island diorama for visual aura rings and effects.
     * Respects an explicit active blessingId (1..6) when set; otherwise evaluates terrain, structures,
     * factions, and projected MC biome.
     */
    public static AuraType dominantElement(AstralWorldState state) {
        if (state == null) {
            return AuraType.NONE;
        }
        AuraType explicit = auraForBlessingId(state.getBlessingId());
        if (explicit != AuraType.NONE) {
            return explicit;
        }
        return computeDominantFromGrid(state, false);
    }

    /**
     * Analyzes island terrain, miniature structures, active blessing, and cleared progression
     * to select the Minecraft status buff aura radiated by a placed Astral Sandbox Table.
     */
    public static AuraType computeTableAura(AstralWorldState state) {
        if (state == null) {
            return AuraType.NONE;
        }
        AuraType explicit = auraForBlessingId(state.getBlessingId());
        if (explicit != AuraType.NONE) {
            return explicit;
        }
        return computeDominantFromGrid(state, true);
    }

    private static AuraType computeDominantFromGrid(AstralWorldState state, boolean includeProgress) {
        int frost = 0;
        int ember = 0;
        int verdant = 0;
        int tidal = 0;
        int voidScore = 0;
        int astral = 0;
        int nonVoidTiles = 0;
        boolean hasWorldTreeOrShrine = false;

        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                int t = state.getTerrain(x, y);
                if (t != AstralWorldState.VOID) {
                    nonVoidTiles++;
                }
                switch (t) {
                    case AstralWorldState.SNOW:
                        frost += 3;
                        break;
                    case AstralWorldState.ICE:
                        frost += 4;
                        break;
                    case AstralWorldState.FIRE:
                        ember += 5;
                        break;
                    case AstralWorldState.ASH:
                        ember += 3;
                        break;
                    case AstralWorldState.SAND:
                        ember += 2;
                        break;
                    case AstralWorldState.GRASS:
                        verdant += 2;
                        break;
                    case AstralWorldState.FOREST:
                        verdant += 4;
                        break;
                    case AstralWorldState.WATER:
                        tidal += 3;
                        break;
                    case AstralWorldState.STEAM:
                        tidal += 3;
                        ember += 1;
                        break;
                    case AstralWorldState.RUIN:
                        voidScore += 2;
                        astral += 1;
                        break;
                    case AstralWorldState.STONE:
                        astral += 1;
                        break;
                    case AstralWorldState.TREE_NODE:
                        astral += 8;
                        verdant += 2;
                        hasWorldTreeOrShrine = true;
                        break;
                    default:
                        break;
                }

                int f = state.getFaction(x, y);
                if (f == AstralWorldState.FACTION_FROST) {
                    frost += 5;
                } else if (f == AstralWorldState.FACTION_SUN) {
                    ember += 5;
                } else if (f == AstralWorldState.FACTION_VOID) {
                    voidScore += 6;
                }

                int s = state.getStructure(x, y);
                switch (s) {
                    case AstralWorldState.STRUCTURE_CAMPFIRE:
                        ember += 5;
                        break;
                    case AstralWorldState.STRUCTURE_TOWER:
                        astral += 4;
                        break;
                    case AstralWorldState.STRUCTURE_BRIDGE:
                        tidal += 4;
                        break;
                    case AstralWorldState.STRUCTURE_SPIKES:
                        ember += 2;
                        voidScore += 2;
                        break;
                    case AstralWorldState.STRUCTURE_SHRINE:
                        astral += 8;
                        hasWorldTreeOrShrine = true;
                        break;
                    case AstralWorldState.STRUCTURE_DEN:
                        voidScore += 5;
                        break;
                    case AstralWorldState.STRUCTURE_PORTAL:
                        voidScore += 8;
                        break;
                    default:
                        break;
                }
            }
        }

        switch (state.getBiomeId()) {
            case AstralWorldState.BIOME_SNOWY:
                frost += 10;
                break;
            case AstralWorldState.BIOME_VOLCANIC:
                ember += 10;
                break;
            case AstralWorldState.BIOME_DESERT:
                ember += 8;
                break;
            case AstralWorldState.BIOME_OCEAN:
                tidal += 10;
                break;
            case AstralWorldState.BIOME_FOREST:
                verdant += 10;
                break;
            case AstralWorldState.BIOME_MOUNTAIN:
                astral += 8;
                frost += 3;
                break;
            case AstralWorldState.BIOME_VOID_END:
                voidScore += 12;
                break;
            default:
                break;
        }

        if (includeProgress && hasWorldTreeOrShrine) {
            int progressBoost = Math.min(20, state.getClearedNodes() * 2 + state.getTrialStars());
            astral += progressBoost;
        }

        if (nonVoidTiles == 0 && state.countStructures() == 0 && state.getBiomeId() == AstralWorldState.BIOME_NONE) {
            return AuraType.NONE;
        }

        AuraType best = AuraType.ASTRAL_HASTE;
        int bestScore = astral;

        if (frost > bestScore) {
            bestScore = frost;
            best = AuraType.FROST_WARD;
        }
        if (ember > bestScore) {
            bestScore = ember;
            best = AuraType.EMBER_VIGOR;
        }
        if (verdant > bestScore) {
            bestScore = verdant;
            best = AuraType.VERDANT_MEND;
        }
        if (tidal > bestScore) {
            bestScore = tidal;
            best = AuraType.TIDAL_SWIFT;
        }
        if (voidScore > bestScore) {
            bestScore = voidScore;
            best = AuraType.VOID_SIGHT;
        }
        return bestScore > 0 ? best : AuraType.NONE;
    }

    /**
     * Returns the primary luminous ARGB color associated with an elemental AuraType.
     */
    public static int auraColorArgb(AuraType aura) {
        if (aura == null) {
            return 0xFFBE9243;
        }
        switch (aura) {
            case FROST_WARD: return 0xFF73C9FF;
            case EMBER_VIGOR: return 0xFFFF8C24;
            case VERDANT_MEND: return 0xFF64BD65;
            case TIDAL_SWIFT: return 0xFF43CBE0;
            case VOID_SIGHT: return 0xFF9D5EFF;
            case ASTRAL_HASTE: return 0xFFFFE670;
            default: return 0xFFBE9243;
        }
    }

    /**
     * Returns the bright accent highlight ARGB color associated with an elemental AuraType.
     */
    public static int auraAccentArgb(AuraType aura) {
        if (aura == null) {
            return 0xFFE5C372;
        }
        switch (aura) {
            case FROST_WARD: return 0xFFE6F7FF;
            case EMBER_VIGOR: return 0xFFFFE670;
            case VERDANT_MEND: return 0xFFB5EB8D;
            case TIDAL_SWIFT: return 0xFFB5FFFF;
            case VOID_SIGHT: return 0xFFE2C4FF;
            case ASTRAL_HASTE: return 0xFFFFF0B3;
            default: return 0xFFE5C372;
        }
    }

    /**
     * Strict anti-exploit server validation for progression rewards triggered by C2S table state syncs.
     * Enforces minimum 10-second payout cooldown, requires strictly positive clearedNodes or trialStars
     * progress, and caps effective delta per sync packet to <= 1 node and <= 3 stars so forged client
     * jumps (e.g. 0 -> 999) cannot farm unbounded XP or boss loot.
     */
    public static SyncDeltaReward evaluateSyncReward(AstralWorldState previous, AstralWorldState next,
                                                     long nowMs, long lastRewardMs) {
        if (previous == null || next == null) {
            return new SyncDeltaReward(0, 0, AuraType.NONE, false);
        }
        AuraType aura = computeTableAura(next);
        if (nowMs < lastRewardMs) {
            return new SyncDeltaReward(0, 0, aura, false);
        }
        long elapsed = nowMs - lastRewardMs;
        if (elapsed >= 0L && elapsed < REWARD_COOLDOWN_MS) {
            return new SyncDeltaReward(0, 0, aura, false);
        }

        int rawNodeDelta = next.getClearedNodes() - previous.getClearedNodes();
        int rawStarDelta = next.getTrialStars() - previous.getTrialStars();
        if (rawNodeDelta <= 0 && rawStarDelta <= 0) {
            return new SyncDeltaReward(0, 0, aura, false);
        }

        boolean suspiciousJump = rawNodeDelta > MAX_NODE_DELTA_PER_SYNC || rawStarDelta > MAX_STAR_DELTA_PER_SYNC;
        int cappedNodes = rawNodeDelta > 0 ? Math.min(rawNodeDelta, MAX_NODE_DELTA_PER_SYNC) : 0;
        int cappedStars = rawStarDelta > 0 ? Math.min(rawStarDelta, MAX_STAR_DELTA_PER_SYNC) : 0;
        int effectiveNextNodes = previous.getClearedNodes() + cappedNodes;
        int effectiveNextStars = previous.getTrialStars() + cappedStars;

        boolean bossMilestone = !suspiciousJump && (
                (cappedNodes > 0 && effectiveNextNodes >= 6 && (effectiveNextNodes % 6 == 0))
                || (cappedStars > 0 && effectiveNextStars >= 18 && previous.getTrialStars() < 18)
        );

        int xp;
        if (cappedNodes > 0 && cappedStars > 0) {
            xp = 16 + cappedStars * 5 + (bossMilestone ? 4 : 0);
        } else if (cappedNodes > 0) {
            xp = bossMilestone ? 30 : (16 + Math.min(5, effectiveNextNodes % 6));
        } else {
            xp = 12 + (cappedStars - 1) * 6 + (bossMilestone ? 4 : 0);
        }
        if (xp < MIN_REWARD_XP) {
            xp = MIN_REWARD_XP;
        } else if (xp > MAX_REWARD_XP) {
            xp = MAX_REWARD_XP;
        }

        int tier;
        if (bossMilestone) {
            tier = 3;
        } else if (cappedStars >= 2 || (cappedNodes > 0 && cappedStars >= 1)
                || (!suspiciousJump && cappedNodes > 0 && effectiveNextNodes >= 3)) {
            tier = 2;
        } else {
            tier = 1;
        }

        return new SyncDeltaReward(xp, tier, aura, true);
    }

    /**
     * Resolves the Elemental Wand overworld pulse effect for a given mode (0..3) and sneak state.
     */
    public static WandPulse wandPulseForMode(int mode, boolean sneaking) {
        int m = Math.floorMod(mode, 4);
        if (!sneaking) {
            switch (m) {
                case 0: return WandPulse.FROST_RING;
                case 1: return WandPulse.EMBER_SPARK;
                case 2: return WandPulse.GALE_LEAP;
                default: return WandPulse.TIDAL_CLEANSE;
            }
        }
        switch (m) {
            case 0: return WandPulse.TIDAL_CLEANSE;
            case 1: return WandPulse.GALE_LEAP;
            case 2: return WandPulse.EMBER_SPARK;
            default: return WandPulse.FROST_RING;
        }
    }

    private static String normalizeBiomeName(String raw) {
        if (raw == null) {
            return "";
        }
        String lower = raw.trim().toLowerCase(Locale.ROOT);
        int colon = lower.lastIndexOf(':');
        if (colon >= 0 && colon + 1 < lower.length()) {
            lower = lower.substring(colon + 1);
        }
        return lower;
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (int i = 0; i < needles.length; i++) {
            if (haystack.indexOf(needles[i]) >= 0) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasToken(String text, String token) {
        int tLen = token.length();
        int idx = text.indexOf(token);
        while (idx >= 0) {
            boolean leftOk = idx == 0 || !isAsciiLetter(text.charAt(idx - 1));
            int end = idx + tLen;
            boolean rightOk = end == text.length() || !isAsciiLetter(text.charAt(end));
            if (leftOk && rightOk) {
                return true;
            }
            idx = text.indexOf(token, idx + 1);
        }
        return false;
    }

    private static boolean isAsciiLetter(char ch) {
        return (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z');
    }
}

package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.AstralWorldBridge;
import com.hoshivel.srmc.core.AstralWorldBridge.AuraType;
import com.hoshivel.srmc.core.AstralWorldBridge.SyncDeltaReward;
import com.hoshivel.srmc.core.AstralWorldBridge.WandPulse;
import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Common/server-only Minecraft overworld link helper for Forge 1.7.10.
 * Uses only dedicated-server-safe BiomeGenBase fields directly.
 */
public final class WorldLinkHelper {
    private static final int MAX_TRACKED_PLAYERS = 2048;
    private static final long COOLDOWN_PRUNE_MS = 60000L;
    private static final long WAND_COOLDOWN_NS = 2_000_000_000L;
    private static final long WAND_PRUNE_NS = 60_000_000_000L;

    private static final Map<UUID, Long> PLAYER_REWARD_MS = new LinkedHashMap<UUID, Long>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Long> eldest) {
            return size() > MAX_TRACKED_PLAYERS;
        }
    };

    private static final Map<UUID, Long> PLAYER_WAND_NS = new LinkedHashMap<UUID, Long>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Long> eldest) {
            return size() > MAX_TRACKED_PLAYERS;
        }
    };

    private static final Map<UUID, Integer> PLAYER_WAND_STEP = new LinkedHashMap<UUID, Integer>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Integer> eldest) {
            return size() > MAX_TRACKED_PLAYERS;
        }
    };

    private WorldLinkHelper() {
    }

    public static int scanBiomeId(World world, int x, int y, int z) {
        if (world == null || !world.blockExists(x, y, z)) {
            return AstralWorldState.BIOME_FOREST;
        }
        BiomeGenBase b = world.getBiomeGenForCoords(x, z);
        String id = (b != null && b.biomeName != null) ? b.biomeName : "Plains";
        float t = b != null ? b.temperature : 0.8f;
        float r = b != null ? b.rainfall : 0.4f;
        int d = world.provider.dimensionId;
        boolean isNether = (d == -1) || world.provider.isHellWorld;
        boolean isEnd = (d == 1);
        return AstralWorldBridge.mapBiome(id, t, r, isNether, isEnd);
    }

    public static synchronized long getPlayerLastRewardMs(UUID playerId) {
        if (playerId == null) {
            return 0L;
        }
        Long ts = PLAYER_REWARD_MS.get(playerId);
        return ts != null ? ts.longValue() : 0L;
    }

    public static synchronized void recordPlayerRewardMs(UUID playerId, long nowMs) {
        if (playerId == null) {
            return;
        }
        pruneStale(PLAYER_REWARD_MS, nowMs, COOLDOWN_PRUNE_MS);
        PLAYER_REWARD_MS.put(playerId, Long.valueOf(nowMs));
    }

    private static synchronized boolean tryAcquireWandCooldown(UUID playerId, long nowNs) {
        if (playerId == null) {
            return false;
        }
        pruneStaleNano(PLAYER_WAND_NS, nowNs, WAND_PRUNE_NS);
        Long prev = PLAYER_WAND_NS.get(playerId);
        if (prev != null && (nowNs - prev.longValue()) < WAND_COOLDOWN_NS) {
            return false;
        }
        PLAYER_WAND_NS.put(playerId, Long.valueOf(nowNs));
        return true;
    }

    private static synchronized int nextWandModeIndex(UUID playerId) {
        Integer cur = PLAYER_WAND_STEP.get(playerId);
        int idx = cur != null ? cur.intValue() : 0;
        PLAYER_WAND_STEP.put(playerId, Integer.valueOf((idx + 1) & 3));
        return idx;
    }

    private static void pruneStale(Map<UUID, Long> map, long nowMs, long ttlMs) {
        if (map.size() < 64) {
            return;
        }
        Iterator<Map.Entry<UUID, Long>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            long ts = entry.getValue().longValue();
            if (nowMs > ts && (nowMs - ts) > ttlMs) {
                it.remove();
            }
        }
    }

    private static void pruneStaleNano(Map<UUID, Long> map, long nowNs, long ttlNs) {
        if (map.size() < 64) {
            return;
        }
        Iterator<Map.Entry<UUID, Long>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            long ts = entry.getValue().longValue();
            if ((nowNs - ts) > ttlNs) {
                it.remove();
            }
        }
    }

    public static void notifyBiomeProjected(EntityPlayerMP player, int biomeId) {
        if (player == null) {
            return;
        }
        player.addChatMessage(
                new ChatComponentTranslation("message.sr_mc.biome_projected", new ChatComponentTranslation(biomeKey(biomeId)))
        );
    }

    public static void notifyScanOpened(EntityPlayerMP player, int biomeId) {
        if (player == null) {
            return;
        }
        player.addChatMessage(
                new ChatComponentTranslation("message.sr_mc.scan_opened", new ChatComponentTranslation(biomeKey(biomeId)))
        );
    }

    public static void emitBiomeProjectEffects(World world, int x, int y, int z) {
        if (world == null || !world.blockExists(x, y, z)) {
            return;
        }
        if (world instanceof WorldServer) {
            ((WorldServer) world).func_147487_a("enchantmenttable", x + 0.5, y + 1.15, z + 0.5, 18, 0.35, 0.35, 0.35, 0.08);
        }
        world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.orb", 0.7f, 1.15f);
    }

    @SuppressWarnings("rawtypes")
    public static void grantSyncReward(World world, int x, int y, int z, EntityPlayerMP player, SyncDeltaReward reward) {
        if (world == null || player == null || reward == null || !reward.valid) {
            return;
        }
        player.addExperience(reward.xpPoints);

        ItemStack gift = createTieredRewardItem(reward.rewardTier, world.rand.nextBoolean());
        if (gift != null && gift.stackSize > 0) {
            player.inventory.addItemStackToInventory(gift);
            if (gift.stackSize > 0) {
                player.entityDropItem(gift, 0.2f);
            }
        }

        int potionId = mapAuraPotionId(reward.aura);
        if (potionId > 0) {
            int duration = reward.aura == AuraType.VOID_SIGHT ? 320 : 240;
            double cx = x + 0.5;
            double cy = y + 0.5;
            double cz = z + 0.5;
            AxisAlignedBB area = AxisAlignedBB.getBoundingBox(cx - 8.0, cy - 8.0, cz - 8.0, cx + 8.0, cy + 8.0, cz + 8.0);
            List nearby = world.getEntitiesWithinAABB(EntityPlayerMP.class, area);
            for (int i = 0; i < nearby.size(); i++) {
                Object obj = nearby.get(i);
                if (obj instanceof EntityPlayerMP) {
                    EntityPlayerMP target = (EntityPlayerMP) obj;
                    if (!target.isDead && target.getDistanceSq(cx, cy, cz) <= 64.0) {
                        target.addPotionEffect(new PotionEffect(potionId, duration, 0, true));
                    }
                }
            }
        }

        if (world instanceof WorldServer) {
            ((WorldServer) world).func_147487_a("enchantmenttable", x + 0.5, y + 1.2, z + 0.5, 20, 0.4, 0.35, 0.4, 0.1);
        }
        world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.orb", 0.8f, 1.2f);
        player.addChatMessage(
                new ChatComponentTranslation(
                        "message.sr_mc.sync_reward",
                        Integer.valueOf(reward.xpPoints),
                        new ChatComponentTranslation(auraKey(reward.aura))
                )
        );
    }

    /**
     * Strictly non-griefing overworld Elemental Wand pulse: zero block edits, zero fire blocks,
     * zero damage; only pushes hostile IMob entities within 4 blocks and applies utility/visual flair.
     */
    public static void triggerWandPulse(World world, EntityPlayerMP player, int x, int y, int z) {
        if (world == null || player == null || !world.blockExists(x, y, z)) {
            return;
        }
        if (!tryAcquireWandCooldown(player.getUniqueID(), System.nanoTime())) {
            player.addChatMessage(new ChatComponentTranslation("message.sr_mc.wand_cooldown"));
            return;
        }

        int modeIdx = nextWandModeIndex(player.getUniqueID());
        WandPulse pulse = AstralWorldBridge.wandPulseForMode(modeIdx, true);
        double cx = x + 0.5;
        double cy = y + 1.05;
        double cz = z + 0.5;

        pushNearbyHostiles(world, cx, cy, cz, pulse == WandPulse.FROST_RING);

        WorldServer serverWorld = (world instanceof WorldServer) ? (WorldServer) world : null;
        switch (pulse) {
            case FROST_RING:
                if (serverWorld != null) {
                    serverWorld.func_147487_a("snowshovel", cx, cy, cz, 22, 0.9, 0.35, 0.9, 0.04);
                }
                world.playSoundEffect(cx, cy, cz, "random.orb", 0.75f, 1.4f);
                break;
            case EMBER_SPARK:
                if (serverWorld != null) {
                    serverWorld.func_147487_a("flame", cx, cy, cz, 18, 0.7, 0.35, 0.7, 0.05);
                    serverWorld.func_147487_a("enchantmenttable", cx, cy + 0.2, cz, 10, 0.5, 0.3, 0.5, 0.05);
                }
                world.playSoundEffect(cx, cy, cz, "mob.ghast.fireball", 0.5f, 1.25f);
                break;
            case GALE_LEAP:
                if (serverWorld != null) {
                    serverWorld.func_147487_a("cloud", player.posX, player.posY + 0.2, player.posZ, 18, 0.45, 0.15, 0.45, 0.06);
                }
                world.playSoundEffect(player.posX, player.posY, player.posZ, "random.bow", 0.75f, 1.2f);
                Vec3 look = player.getLookVec();
                player.motionX = clampVelocity(look.xCoord * 0.52, 0.55);
                player.motionY = 0.60;
                player.motionZ = clampVelocity(look.zCoord * 0.52, 0.55);
                player.fallDistance = 0.0f;
                player.velocityChanged = true;
                break;
            case TIDAL_CLEANSE:
                if (serverWorld != null) {
                    serverWorld.func_147487_a("splash", player.posX, player.posY + 0.9, player.posZ, 24, 0.6, 0.4, 0.6, 0.08);
                }
                world.playSoundEffect(player.posX, player.posY, player.posZ, "liquid.splash", 0.75f, 1.15f);
                player.extinguish();
                player.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 80, 0, true));
                break;
            default:
                break;
        }

        player.addChatMessage(
                new ChatComponentTranslation("message.sr_mc.wand_pulse", new ChatComponentTranslation(pulseKey(pulse)))
        );
    }

    @SuppressWarnings("rawtypes")
    private static void pushNearbyHostiles(World world, double cx, double cy, double cz, boolean chill) {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(cx - 4.0, cy - 2.0, cz - 4.0, cx + 4.0, cy + 3.0, cz + 4.0);
        List entities = world.getEntitiesWithinAABB(EntityLivingBase.class, box);
        for (int i = 0; i < entities.size(); i++) {
            Object obj = entities.get(i);
            if (!(obj instanceof EntityLivingBase)) {
                continue;
            }
            EntityLivingBase mob = (EntityLivingBase) obj;
            if (!(mob instanceof IMob) || mob.isDead || mob.getDistanceSq(cx, cy, cz) > 16.0) {
                continue;
            }
            double dx = mob.posX - cx;
            double dz = mob.posZ - cz;
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 0.05) {
                dx = 0.5;
                dz = 0.0;
                len = 0.5;
            }
            mob.motionX = clampVelocity((dx / len) * 0.55, 0.65);
            mob.motionY = 0.24;
            mob.motionZ = clampVelocity((dz / len) * 0.55, 0.65);
            mob.velocityChanged = true;
            if (chill) {
                mob.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 0, true));
            }
        }
    }

    private static ItemStack createTieredRewardItem(int tier, boolean alt) {
        if (tier >= 3) {
            return new ItemStack(Items.diamond, 1);
        }
        if (tier == 2) {
            return alt ? new ItemStack(Items.emerald, 1) : new ItemStack(Items.blaze_powder, 2);
        }
        return alt ? new ItemStack(Items.glowstone_dust, 2) : new ItemStack(Items.dye, 2, 4);
    }

    private static int mapAuraPotionId(AuraType aura) {
        if (aura == null) {
            return 0;
        }
        switch (aura) {
            case FROST_WARD: return Potion.resistance.id;
            case EMBER_VIGOR: return Potion.fireResistance.id;
            case VERDANT_MEND: return Potion.regeneration.id;
            case TIDAL_SWIFT: return Potion.moveSpeed.id;
            case VOID_SIGHT: return Potion.nightVision.id;
            case ASTRAL_HASTE: return Potion.digSpeed.id;
            default: return 0;
        }
    }

    private static double clampVelocity(double v, double maxAbs) {
        return Math.max(-maxAbs, Math.min(maxAbs, v));
    }

    public static String biomeKey(int biomeId) {
        int id = (biomeId >= AstralWorldState.BIOME_SNOWY && biomeId <= AstralWorldState.BIOME_VOID_END)
                ? biomeId : AstralWorldState.BIOME_FOREST;
        return "biome.sr_mc." + id;
    }

    public static String auraKey(AuraType aura) {
        if (aura == null) {
            return "aura.sr_mc.astral_haste";
        }
        switch (aura) {
            case FROST_WARD: return "aura.sr_mc.frost_ward";
            case EMBER_VIGOR: return "aura.sr_mc.ember_vigor";
            case VERDANT_MEND: return "aura.sr_mc.verdant_mend";
            case TIDAL_SWIFT: return "aura.sr_mc.tidal_swift";
            case VOID_SIGHT: return "aura.sr_mc.void_sight";
            default: return "aura.sr_mc.astral_haste";
        }
    }

    public static String pulseKey(WandPulse pulse) {
        if (pulse == null) {
            return "pulse.sr_mc.frost_ring";
        }
        switch (pulse) {
            case FROST_RING: return "pulse.sr_mc.frost_ring";
            case EMBER_SPARK: return "pulse.sr_mc.ember_spark";
            case GALE_LEAP: return "pulse.sr_mc.gale_leap";
            case TIDAL_CLEANSE: return "pulse.sr_mc.tidal_cleanse";
            default: return "pulse.sr_mc.frost_ring";
        }
    }
}

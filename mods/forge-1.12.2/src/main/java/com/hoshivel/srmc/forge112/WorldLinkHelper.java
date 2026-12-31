package com.hoshivel.srmc.forge112;

import com.hoshivel.srmc.core.AstralWorldBridge;
import com.hoshivel.srmc.core.AstralWorldBridge.AuraType;
import com.hoshivel.srmc.core.AstralWorldBridge.SyncDeltaReward;
import com.hoshivel.srmc.core.AstralWorldBridge.WandPulse;
import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Common/server-only Minecraft overworld link helper for Forge 1.12.2.
 * Uses only dedicated-server-safe Biome registry & climate methods.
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

    public static int scanBiomeId(World world, BlockPos pos) {
        if (world == null || pos == null || !world.isBlockLoaded(pos)) {
            return AstralWorldState.BIOME_FOREST;
        }
        Biome b = world.getBiome(pos);
        ResourceLocation key = b.getRegistryName();
        String id = key != null ? key.toString() : "minecraft:plains";
        float t = b.getDefaultTemperature();
        float r = b.getRainfall();
        int d = world.provider.getDimension();
        boolean isNether = (d == -1) || world.provider.doesWaterVaporize();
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
        player.sendStatusMessage(
                new TextComponentTranslation("message.sr_mc.biome_projected", new TextComponentTranslation(biomeKey(biomeId))),
                true
        );
    }

    public static void notifyScanOpened(EntityPlayerMP player, int biomeId) {
        if (player == null) {
            return;
        }
        player.sendStatusMessage(
                new TextComponentTranslation("message.sr_mc.scan_opened", new TextComponentTranslation(biomeKey(biomeId))),
                true
        );
    }

    public static void emitBiomeProjectEffects(WorldServer world, BlockPos pos) {
        if (world == null || pos == null || !world.isBlockLoaded(pos)) {
            return;
        }
        world.spawnParticle(
                EnumParticleTypes.ENCHANTMENT_TABLE,
                pos.getX() + 0.5,
                pos.getY() + 1.15,
                pos.getZ() + 0.5,
                18,
                0.35,
                0.35,
                0.35,
                0.08
        );
        world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 0.75f, 1.15f);
    }

    public static void grantSyncReward(WorldServer world, BlockPos pos, EntityPlayerMP player, SyncDeltaReward reward) {
        if (world == null || pos == null || player == null || reward == null || !reward.valid) {
            return;
        }
        player.addExperience(reward.xpPoints);

        ItemStack gift = createTieredRewardItem(reward.rewardTier, world.rand.nextBoolean());
        if (!gift.isEmpty()) {
            player.inventory.addItemStackToInventory(gift);
            if (!gift.isEmpty()) {
                player.dropItem(gift, false);
            }
        }

        Potion potion = mapAuraPotion(reward.aura);
        if (potion != null) {
            int duration = reward.aura == AuraType.VOID_SIGHT ? 320 : 240;
            double cx = pos.getX() + 0.5;
            double cy = pos.getY() + 0.5;
            double cz = pos.getZ() + 0.5;
            AxisAlignedBB area = new AxisAlignedBB(pos).grow(8.0);
            List<EntityPlayerMP> nearby = world.getEntitiesWithinAABB(EntityPlayerMP.class, area);
            for (int i = 0; i < nearby.size(); i++) {
                EntityPlayerMP target = nearby.get(i);
                if (!target.isSpectator() && target.getDistanceSq(cx, cy, cz) <= 64.0) {
                    target.addPotionEffect(new PotionEffect(potion, duration, 0, true, true));
                }
            }
        }

        world.spawnParticle(
                EnumParticleTypes.ENCHANTMENT_TABLE,
                pos.getX() + 0.5,
                pos.getY() + 1.2,
                pos.getZ() + 0.5,
                20,
                0.4,
                0.35,
                0.4,
                0.1
        );
        world.playSound(null, pos, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.BLOCKS, 0.8f, 1.2f);
        player.sendStatusMessage(
                new TextComponentTranslation(
                        "message.sr_mc.sync_reward",
                        Integer.valueOf(reward.xpPoints),
                        new TextComponentTranslation(auraKey(reward.aura))
                ),
                true
        );
    }

    /**
     * Strictly non-griefing overworld Elemental Wand pulse: zero block edits, zero fire blocks,
     * zero damage; only pushes hostile IMob entities within 4 blocks and applies utility/visual flair.
     */
    public static void triggerWandPulse(WorldServer world, EntityPlayerMP player, ItemStack stack, BlockPos clickedPos) {
        if (world == null || player == null || clickedPos == null || !world.isBlockLoaded(clickedPos)) {
            return;
        }
        if (!tryAcquireWandCooldown(player.getUniqueID(), System.nanoTime())) {
            player.sendStatusMessage(new TextComponentTranslation("message.sr_mc.wand_cooldown"), true);
            return;
        }
        if (stack != null && !stack.isEmpty()) {
            player.getCooldownTracker().setCooldown(stack.getItem(), AstralWorldBridge.WAND_COOLDOWN_TICKS);
        }

        int modeIdx = nextWandModeIndex(player.getUniqueID());
        WandPulse pulse = AstralWorldBridge.wandPulseForMode(modeIdx, true);
        double cx = clickedPos.getX() + 0.5;
        double cy = clickedPos.getY() + 1.05;
        double cz = clickedPos.getZ() + 0.5;

        pushNearbyHostiles(world, cx, cy, cz, pulse == WandPulse.FROST_RING);

        switch (pulse) {
            case FROST_RING:
                world.spawnParticle(EnumParticleTypes.SNOW_SHOVEL, cx, cy, cz, 22, 0.9, 0.35, 0.9, 0.04);
                world.playSound(null, clickedPos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS, 0.75f, 1.4f);
                break;
            case EMBER_SPARK:
                world.spawnParticle(EnumParticleTypes.FLAME, cx, cy, cz, 18, 0.7, 0.35, 0.7, 0.05);
                world.spawnParticle(EnumParticleTypes.ENCHANTMENT_TABLE, cx, cy + 0.2, cz, 10, 0.5, 0.3, 0.5, 0.05);
                world.playSound(null, clickedPos, SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 0.55f, 1.25f);
                break;
            case GALE_LEAP:
                world.spawnParticle(EnumParticleTypes.CLOUD, player.posX, player.posY + 0.2, player.posZ, 18, 0.45, 0.15, 0.45, 0.06);
                world.playSound(null, player.getPosition(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.75f, 1.2f);
                Vec3d look = player.getLookVec();
                player.motionX = clampVelocity(look.x * 0.52, 0.55);
                player.motionY = 0.60;
                player.motionZ = clampVelocity(look.z * 0.52, 0.55);
                player.fallDistance = 0.0f;
                player.velocityChanged = true;
                break;
            case TIDAL_CLEANSE:
                world.spawnParticle(EnumParticleTypes.WATER_SPLASH, player.posX, player.posY + 0.9, player.posZ, 24, 0.6, 0.4, 0.6, 0.08);
                world.playSound(null, player.getPosition(), SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.PLAYERS, 0.75f, 1.15f);
                player.extinguish();
                player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 80, 0, true, true));
                break;
            default:
                break;
        }

        player.sendStatusMessage(
                new TextComponentTranslation("message.sr_mc.wand_pulse", new TextComponentTranslation(pulseKey(pulse))),
                true
        );
    }

    private static void pushNearbyHostiles(WorldServer world, double cx, double cy, double cz, boolean chill) {
        AxisAlignedBB box = new AxisAlignedBB(cx - 4.0, cy - 2.0, cz - 4.0, cx + 4.0, cy + 3.0, cz + 4.0);
        List<EntityLivingBase> entities = world.getEntitiesWithinAABB(EntityLivingBase.class, box);
        for (int i = 0; i < entities.size(); i++) {
            EntityLivingBase mob = entities.get(i);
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
                mob.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 0, true, true));
            }
        }
    }

    private static ItemStack createTieredRewardItem(int tier, boolean alt) {
        if (tier >= 3) {
            return new ItemStack(Items.DIAMOND, 1);
        }
        if (tier == 2) {
            return alt ? new ItemStack(Items.EMERALD, 1) : new ItemStack(Items.BLAZE_POWDER, 2);
        }
        return alt ? new ItemStack(Items.GLOWSTONE_DUST, 2) : new ItemStack(Items.DYE, 2, 4);
    }

    private static Potion mapAuraPotion(AuraType aura) {
        if (aura == null) {
            return null;
        }
        switch (aura) {
            case FROST_WARD: return MobEffects.RESISTANCE;
            case EMBER_VIGOR: return MobEffects.FIRE_RESISTANCE;
            case VERDANT_MEND: return MobEffects.REGENERATION;
            case TIDAL_SWIFT: return MobEffects.SPEED;
            case VOID_SIGHT: return MobEffects.NIGHT_VISION;
            case ASTRAL_HASTE: return MobEffects.HASTE;
            default: return null;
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

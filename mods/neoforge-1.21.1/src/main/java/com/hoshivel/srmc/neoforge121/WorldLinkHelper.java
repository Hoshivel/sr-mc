package com.hoshivel.srmc.neoforge121;

import com.hoshivel.srmc.core.AstralWorldBridge;
import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Server-safe Minecraft 1.21.1 world-link helper for NeoForge: biome scanning, table buff auras,
 * bounded anti-exploit sync rewards, and non-griefing Elemental Wand pulses.
 */
public final class WorldLinkHelper {
    private static final int MAX_TRACKED_PLAYERS = 2048;
    private static final long STALE_ENTRY_MS = 60_000L;
    private static final long WAND_COOLDOWN_MS = 2_000L;

    private static final Map<UUID, Long> PLAYER_REWARD_TIMES = new LinkedHashMap<UUID, Long>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Long> eldest) {
            return size() > MAX_TRACKED_PLAYERS;
        }
    };

    private static final Map<UUID, Long> PLAYER_WAND_TIMES = new LinkedHashMap<UUID, Long>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Long> eldest) {
            return size() > MAX_TRACKED_PLAYERS;
        }
    };

    private WorldLinkHelper() {
    }

    public static int scanBiomeId(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null || !level.isLoaded(pos)) {
            return AstralWorldState.BIOME_FOREST;
        }
        Holder<Biome> holder = level.getBiome(pos);
        String id = holder.unwrapKey()
                .map(k -> k.location().toString())
                .orElse("minecraft:plains");
        float temp = holder.value().getBaseTemperature();
        float rainfall = holder.value().hasPrecipitation() ? 0.5f : 0.0f;
        boolean isNether = level.dimension() == Level.NETHER;
        boolean isEnd = level.dimension() == Level.END;
        return AstralWorldBridge.mapBiome(id, temp, rainfall, isNether, isEnd);
    }

    public static long getPlayerLastRewardMs(UUID playerId) {
        if (playerId == null) {
            return 0L;
        }
        long nowMs = System.currentTimeMillis();
        synchronized (PLAYER_REWARD_TIMES) {
            pruneOldEntries(PLAYER_REWARD_TIMES, nowMs);
            Long prev = PLAYER_REWARD_TIMES.get(playerId);
            return prev != null ? prev : 0L;
        }
    }

    public static void recordPlayerRewardMs(UUID playerId, long nowMs) {
        if (playerId == null) {
            return;
        }
        synchronized (PLAYER_REWARD_TIMES) {
            pruneOldEntries(PLAYER_REWARD_TIMES, nowMs);
            PLAYER_REWARD_TIMES.put(playerId, nowMs);
        }
    }

    public static Component biomeNameComponent(int biomeId) {
        int clamped = (biomeId >= AstralWorldState.BIOME_SNOWY && biomeId <= AstralWorldState.BIOME_VOID_END)
                ? biomeId : AstralWorldState.BIOME_FOREST;
        return Component.translatable("biome.sr_mc." + clamped);
    }

    public static Component auraNameComponent(AstralWorldBridge.AuraType aura) {
        if (aura == null || aura == AstralWorldBridge.AuraType.NONE) {
            return Component.translatable("aura.sr_mc.astral_haste");
        }
        return Component.translatable("aura.sr_mc." + aura.name().toLowerCase(Locale.ROOT));
    }

    public static Component pulseNameComponent(AstralWorldBridge.WandPulse pulse) {
        if (pulse == null) {
            return Component.translatable("pulse.sr_mc.frost_ring");
        }
        return Component.translatable("pulse.sr_mc." + pulse.name().toLowerCase(Locale.ROOT));
    }

    public static void notifyBiomeProjected(ServerLevel level, ServerPlayer player, BlockPos pos,
                                            int biomeId, boolean isScanCommand) {
        if (level == null || pos == null || !level.isLoaded(pos)) {
            return;
        }
        level.sendParticles(ParticleTypes.ENCHANT,
                pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                20, 0.45, 0.35, 0.45, 0.05);
        level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.8f, 1.15f);
        if (player != null) {
            String key = isScanCommand ? "message.sr_mc.scan_opened" : "message.sr_mc.biome_projected";
            player.displayClientMessage(Component.translatable(key, biomeNameComponent(biomeId)), true);
        }
    }

    public static void grantSyncReward(ServerLevel level, ServerPlayer player, BlockPos pos,
                                       AstralWorldBridge.SyncDeltaReward reward) {
        if (level == null || player == null || pos == null || reward == null || !reward.valid) {
            return;
        }
        player.giveExperiencePoints(reward.xpPoints);

        ItemStack gift;
        if (reward.rewardTier >= 3) {
            gift = new ItemStack(Items.DIAMOND, 1);
        } else if (reward.rewardTier == 2) {
            gift = (reward.aura == AstralWorldBridge.AuraType.EMBER_VIGOR)
                    ? new ItemStack(Items.BLAZE_POWDER, 2)
                    : new ItemStack(Items.EMERALD, 1);
        } else {
            gift = (reward.aura == AstralWorldBridge.AuraType.ASTRAL_HASTE
                    || reward.aura == AstralWorldBridge.AuraType.EMBER_VIGOR)
                    ? new ItemStack(Items.GLOWSTONE_DUST, 2)
                    : new ItemStack(Items.LAPIS_LAZULI, 2);
        }
        player.addItem(gift);
        if (!gift.isEmpty()) {
            player.drop(gift, false);
        }

        Holder<MobEffect> auraEffect = mobEffectForAura(reward.aura);
        if (auraEffect != null) {
            int duration = reward.aura == AstralWorldBridge.AuraType.VOID_SIGHT ? 320 : 240;
            Vec3 center = Vec3.atCenterOf(pos);
            for (ServerPlayer nearby : level.players()) {
                if (!nearby.isSpectator() && nearby.distanceToSqr(center) <= 64.0) {
                    nearby.addEffect(new MobEffectInstance(auraEffect, duration, 0, true, true));
                }
            }
        }

        level.sendParticles(ParticleTypes.ENCHANT,
                pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                24, 0.5, 0.4, 0.5, 0.08);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9f, 1.2f);
        player.displayClientMessage(Component.translatable(
                "message.sr_mc.reward_granted",
                String.valueOf(reward.xpPoints),
                auraNameComponent(reward.aura)
        ), true);
    }

    public static boolean triggerWandPulse(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos clickedPos) {
        if (level == null || player == null || stack == null) {
            return false;
        }
        BlockPos samplePos = clickedPos != null ? clickedPos : player.blockPosition();
        if (!level.isLoaded(samplePos)) {
            return false;
        }
        long nowMs = System.currentTimeMillis();
        boolean onCooldown = false;
        synchronized (PLAYER_WAND_TIMES) {
            pruneOldEntries(PLAYER_WAND_TIMES, nowMs);
            Long prev = PLAYER_WAND_TIMES.get(player.getUUID());
            if (prev != null && (nowMs < prev || (nowMs - prev) < WAND_COOLDOWN_MS)) {
                onCooldown = true;
            } else {
                PLAYER_WAND_TIMES.put(player.getUUID(), nowMs);
            }
        }
        if (onCooldown) {
            player.displayClientMessage(Component.translatable("message.sr_mc.wand_cooldown"), true);
            return false;
        }
        player.getCooldowns().addCooldown(stack.getItem(), AstralWorldBridge.WAND_COOLDOWN_TICKS);

        int biomeId = scanBiomeId(level, samplePos);
        AstralWorldBridge.WandPulse pulse = AstralWorldBridge.wandPulseForMode(biomeId % 4, true);

        switch (pulse) {
            case FROST_RING:
                level.sendParticles(ParticleTypes.SNOWFLAKE,
                        player.getX(), player.getY() + 0.9, player.getZ(),
                        28, 1.5, 0.4, 1.5, 0.05);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, true));
                pushNearbyEnemies(level, player);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.35f);
                break;
            case EMBER_SPARK:
                level.sendParticles(ParticleTypes.FLAME,
                        player.getX(), player.getY() + 0.9, player.getZ(),
                        28, 1.5, 0.4, 1.5, 0.04);
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 80, 0, true, true));
                pushNearbyEnemies(level, player);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 0.95f);
                break;
            case GALE_LEAP: {
                level.sendParticles(ParticleTypes.ENCHANT,
                        player.getX(), player.getY() + 0.6, player.getZ(),
                        24, 0.6, 0.3, 0.6, 0.1);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, true, true));
                Vec3 look = player.getLookAngle();
                double horiz = Math.hypot(look.x, look.z);
                double vx = horiz > 1e-4 ? (look.x / horiz) * 0.32 : 0.0;
                double vz = horiz > 1e-4 ? (look.z / horiz) * 0.32 : 0.0;
                player.setDeltaMovement(vx, 0.36, vz);
                player.fallDistance = 0f;
                player.hurtMarked = true;
                level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.75f, 1.4f);
                break;
            }
            case TIDAL_CLEANSE:
                level.sendParticles(ParticleTypes.SPLASH,
                        player.getX(), player.getY() + 0.9, player.getZ(),
                        28, 0.8, 0.5, 0.8, 0.08);
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, true));
                player.clearFire();
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.15f);
                break;
            default:
                break;
        }

        player.displayClientMessage(Component.translatable("message.sr_mc.wand_pulse", pulseNameComponent(pulse)), true);
        return true;
    }

    private static void pushNearbyEnemies(ServerLevel level, ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(4.0, 2.0, 4.0);
        List<LivingEntity> entities = level.getEntitiesOfClass(
                LivingEntity.class,
                box,
                e -> e instanceof Enemy && e.isAlive() && e.distanceToSqr(player) <= 16.0
        );
        for (LivingEntity enemy : entities) {
            double dx = enemy.getX() - player.getX();
            double dz = enemy.getZ() - player.getZ();
            double len = Math.hypot(dx, dz);
            double pushX = len > 1e-4 ? (dx / len) * 0.45 : 0.0;
            double pushZ = len > 1e-4 ? (dz / len) * 0.45 : 0.0;
            enemy.setDeltaMovement(pushX, 0.22, pushZ);
            enemy.hurtMarked = true;
        }
    }

    private static Holder<MobEffect> mobEffectForAura(AstralWorldBridge.AuraType aura) {
        if (aura == null) {
            return null;
        }
        switch (aura) {
            case FROST_WARD: return MobEffects.DAMAGE_RESISTANCE;
            case EMBER_VIGOR: return MobEffects.FIRE_RESISTANCE;
            case VERDANT_MEND: return MobEffects.REGENERATION;
            case TIDAL_SWIFT: return MobEffects.MOVEMENT_SPEED;
            case VOID_SIGHT: return MobEffects.NIGHT_VISION;
            case ASTRAL_HASTE: return MobEffects.DIG_SPEED;
            default: return null;
        }
    }

    private static void pruneOldEntries(Map<UUID, Long> map, long nowMs) {
        Iterator<Map.Entry<UUID, Long>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            Long ts = entry.getValue();
            if (ts == null || (nowMs >= ts && (nowMs - ts) > STALE_ENTRY_MS)) {
                it.remove();
            }
        }
    }
}

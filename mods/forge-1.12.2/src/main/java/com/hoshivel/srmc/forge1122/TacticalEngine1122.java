package com.hoshivel.srmc.forge1122;

import com.hoshivel.srmc.core.ArenaSpec;
import com.hoshivel.srmc.core.ElementalRules;
import com.hoshivel.srmc.core.SafeRestoreTracker;
import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityHusk;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityStray;
import net.minecraft.entity.monster.EntityWitherSkeleton;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.SPacketTitle;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Full elemental terrain tactics and Frostfire Crossing 3-wave arena engine for Forge 1.12.2.
 */
public class TacticalEngine1122 {
    private static final class PlayerState {
        boolean welcomed;
        boolean safeMode = true;
        int cooldown;
        int reactions;
        int kills;
        boolean inArena;
        int arenaId;
        int wave;
        int blessing;
        boolean blessingOfferReady;
        int victoryCountdown;
        double returnX;
        double returnY;
        double returnZ;
        float returnYaw;
        float returnPitch;
        int returnDim;
        boolean hasReturnPos;
    }

    private static final class MobStatus {
        int burnTicks;
        int frostStacks;
        int vineTicks;
        int riftPushedTicks;
        double riftStartY;
    }

    private static final class ArenaState {
        final int arenaId;
        final UUID ownerId;
        final int dimId;
        final int originX;
        final int originY;
        final int originZ;
        int prevMobCount;
        final Set<UUID> mobIds = new HashSet<UUID>();

        ArenaState(int arenaId, UUID ownerId, int dimId, int originX, int originY, int originZ) {
            this.arenaId = arenaId;
            this.ownerId = ownerId;
            this.dimId = dimId;
            this.originX = originX;
            this.originY = originY;
            this.originZ = originZ;
        }
    }

    private final Map<UUID, PlayerState> players = new HashMap<UUID, PlayerState>();
    private final Map<UUID, MobStatus> mobStatuses = new HashMap<UUID, MobStatus>();
    private final SafeRestoreTracker<IBlockState> tracker = new SafeRestoreTracker<IBlockState>();
    private final Map<Integer, ArenaState> arenas = new HashMap<Integer, ArenaState>();
    private int nextArenaId = 1;
    private int tickCounter;

    public void reset() {
        players.clear();
        mobStatuses.clear();
        tracker.clear();
        arenas.clear();
        nextArenaId = 1;
        tickCounter = 0;
    }

    private ArenaState getPlayerArena(PlayerState st) {
        return st.arenaId > 0 ? arenas.get(st.arenaId) : null;
    }

    private ArenaState findOverlappingArena(int dimId, int ox, int oy, int oz) {
        for (ArenaState a : arenas.values()) {
            if (a.dimId == dimId && ArenaSpec.overlaps(a.originX, a.originY, a.originZ, ox, oy, oz)) {
                return a;
            }
        }
        return null;
    }

    private ArenaState findArenaByMob(UUID mobId) {
        for (ArenaState a : arenas.values()) {
            if (a.mobIds.contains(mobId)) {
                return a;
            }
        }
        return null;
    }

    private PlayerState getPlayerState(EntityPlayerMP player) {
        UUID id = player.getUniqueID();
        PlayerState st = players.get(id);
        if (st == null) {
            st = new PlayerState();
            players.put(id, st);
        }
        return st;
    }

    private MobStatus getMobStatus(UUID mobId) {
        MobStatus st = mobStatuses.get(mobId);
        if (st == null) {
            st = new MobStatus();
            mobStatuses.put(mobId, st);
        }
        return st;
    }

    public void onPlayerJoin(EntityPlayerMP player) {
        PlayerState st = getPlayerState(player);
        if (!st.welcomed) {
            st.welcomed = true;
            CommandSr.sendWelcome(player);
        }
    }

    public void shutdown(MinecraftServer server) {
        if (server != null) {
            for (SafeRestoreTracker.Entry<IBlockState> entry : tracker.drainAll()) {
                restoreEntry(server, entry);
            }
            for (ArenaState a : arenas.values()) {
                WorldServer arenaWorld = server.getWorld(a.dimId);
                if (arenaWorld != null) {
                    clearArenaEntities(arenaWorld, a);
                    clearArenaBlocks(arenaWorld, a);
                }
            }
        }
        reset();
    }

    private void restoreArenaMarkers(MinecraftServer server, int arenaId) {
        if (server == null || arenaId <= 0) return;
        for (SafeRestoreTracker.Entry<IBlockState> entry : tracker.drainArenaOwned(arenaId)) {
            restoreEntry(server, entry);
        }
    }

    public void onPlayerLogout(EntityPlayerMP player) {
        PlayerState st = getPlayerState(player);
        ArenaState a = getPlayerArena(st);
        if (st.inArena && a != null && player.getUniqueID().equals(a.ownerId)) {
            if (st.hasReturnPos && player.dimension == a.dimId && player.dimension != st.returnDim) {
                // Keep arena island intact if player disconnected inside the arena after entering from another dim.
                return;
            }
            MinecraftServer server = player.server;
            WorldServer arenaWorld = server != null ? server.getWorld(a.dimId) : null;
            restoreArenaMarkers(server, a.arenaId);
            if (arenaWorld != null) {
                clearArenaEntities(arenaWorld, a);
                clearArenaBlocks(arenaWorld, a);
            }
            if (st.hasReturnPos && player.dimension == st.returnDim) {
                player.setPositionAndRotation(st.returnX, st.returnY, st.returnZ, st.returnYaw, st.returnPitch);
            }
            clearBlessing(player, st);
            arenas.remove(a.arenaId);
            st.inArena = false;
            st.arenaId = 0;
            st.wave = 0;
            st.victoryCountdown = 0;
            st.hasReturnPos = false;
        }
    }

    public void toggleSafeMode(EntityPlayerMP player) {
        PlayerState st = getPlayerState(player);
        st.safeMode = !st.safeMode;
        if (st.safeMode) {
            sendMsg(player, "✔ 開放世界地形保護已開啟：所有臨時地形會在數秒後自動復原。", TextFormatting.GREEN);
        } else {
            sendMsg(player, "⚠ 開放世界地形保護已關閉：符印改造將保留（浮島戰場內仍自動復原）。", TextFormatting.YELLOW);
        }
    }

    private void clearBlessing(EntityPlayerMP player, PlayerState st) {
        if (st.blessing == SrConstants.BLESSING_SWIFT) {
            player.removePotionEffect(MobEffects.SPEED);
        }
        st.blessing = SrConstants.BLESSING_NONE;
        st.blessingOfferReady = false;
    }

    public void pickBlessing(EntityPlayerMP player, int choice) {
        if (choice < 1 || choice > 3) {
            sendMsg(player, "用法：/sr pick <1|2|3>（1 野火增幅 / 2 永凍碎裂 / 3 疾風躍動）", TextFormatting.YELLOW);
            return;
        }
        PlayerState st = getPlayerState(player);
        ArenaState activeArena = getPlayerArena(st);
        if (activeArena == null || !st.inArena || st.wave < 2 || !st.blessingOfferReady) {
            sendMsg(player, "⚠ 目前無可領取的波次祝福（需於浮島戰場第 2、3 波剛開始時選擇）。", TextFormatting.YELLOW);
            return;
        }
        if (st.blessing == SrConstants.BLESSING_SWIFT && choice != SrConstants.BLESSING_SWIFT) {
            player.removePotionEffect(MobEffects.SPEED);
        }
        st.blessing = choice;
        st.blessingOfferReady = false;
        if (choice == SrConstants.BLESSING_SWIFT) {
            player.addPotionEffect(new PotionEffect(MobEffects.SPEED, 2400, 0, true, false));
        }
        playSound(player.world, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.8f, 1.25f);
        sendMsg(
            player,
            "✦ 已選擇祝福【" + SrConstants.blessingDisplayName(choice) + "】：" + SrConstants.blessingDescription(choice),
            choice == SrConstants.BLESSING_WILDFIRE ? TextFormatting.RED : (choice == SrConstants.BLESSING_PERMAFROST ? TextFormatting.AQUA : TextFormatting.GREEN)
        );
    }

    public void giveKit(EntityPlayerMP player, boolean notify) {
        for (int i = 0; i < player.inventory.mainInventory.size(); i++) {
            if (CommandSr.getRuneId(player.inventory.mainInventory.get(i)) != null) {
                player.inventory.mainInventory.set(i, ItemStack.EMPTY);
            }
        }
        for (int i = 0; i < player.inventory.offHandInventory.size(); i++) {
            if (CommandSr.getRuneId(player.inventory.offHandInventory.get(i)) != null) {
                player.inventory.offHandInventory.set(i, ItemStack.EMPTY);
            }
        }
        giveOrDrop(player, CommandSr.createRuneStack(SrConstants.RUNE_FLAME, TextFormatting.GOLD));
        giveOrDrop(player, CommandSr.createRuneStack(SrConstants.RUNE_FROST, TextFormatting.AQUA));
        giveOrDrop(player, CommandSr.createRuneStack(SrConstants.RUNE_WALL, TextFormatting.GRAY));
        giveOrDrop(player, CommandSr.createRuneStack(SrConstants.RUNE_VINE, TextFormatting.GREEN));
        giveOrDrop(player, CommandSr.createRuneStack(SrConstants.RUNE_RIFT, TextFormatting.LIGHT_PURPLE));
        player.inventoryContainer.detectAndSendChanges();
        playSound(player.world, player.posX, player.posY, player.posZ, SoundEvents.ITEM_ARMOR_EQUIP_GENERIC, SoundCategory.PLAYERS, 0.9f, 1.1f);
        if (notify) {
            sendMsg(player, "⚔ 已發放 5 枚元素符印（含界躍震退符印）！手持右鍵即可施放（預設開啟地形自動復原）。", TextFormatting.AQUA);
        }
    }

    private void giveOrDrop(EntityPlayerMP player, ItemStack stack) {
        if (!player.inventory.addItemStackToInventory(stack)) {
            player.dropItem(stack, false);
        }
    }

    public void tryStartArena(EntityPlayerMP player) {
        PlayerState st = getPlayerState(player);
        WorldServer world = player.getServerWorld();
        ArenaState existing = getPlayerArena(st);

        if (existing != null && st.inArena) {
            WorldServer arenaWorld = player.server.getWorld(existing.dimId);
            if (arenaWorld == null || !areArenaCornersLoaded(arenaWorld, existing.originX, existing.originY, existing.originZ)) {
                sendMsg(player, "⚠ 浮島戰場建立失敗（區塊未完全載入），已取消傳送以免跌落。", TextFormatting.YELLOW);
                return;
            }
            restoreArenaMarkers(player.server, existing.arenaId);
            clearArenaEntities(arenaWorld, existing);
            buildArena(arenaWorld, existing.originX, existing.originY, existing.originZ);
            beginPlayerInArena(player, arenaWorld, st, existing);
            return;
        }

        int ox = MathHelper.floor(player.posX);
        int oy = MathHelper.floor(player.posY) + ArenaSpec.ORIGIN_Y_OFFSET;
        int oz = MathHelper.floor(player.posZ);

        if (findOverlappingArena(player.dimension, ox, oy, oz) != null) {
            TextComponentString busy = new TextComponentString("⚠ 目前此區域已有另一場「霜焰斷橋」浮島戰場進行中，請移至遠處或等待結束後再開始（可先 ");
            busy.getStyle().setColor(TextFormatting.YELLOW);
            busy.appendSibling(CommandSr.makeCmdButton("[⚔ 領取5元素符印]", "/sr kit", TextFormatting.AQUA, true, "在當前位置自由試用 5 枚元素符印"));
            TextComponentString end = new TextComponentString(" ）。");
            end.getStyle().setColor(TextFormatting.YELLOW);
            busy.appendSibling(end);
            player.sendMessage(busy);
            return;
        }

        if (oy + ArenaSpec.MAX_Y >= world.getHeight() || oy + ArenaSpec.MIN_Y < 1) {
            sendMsg(player, "⚠ 上方空間不足（需要 23×14×23 淨空且高於地面 24 格），請移至空曠戶外後再輸入 /sr play！", TextFormatting.YELLOW);
            return;
        }

        boolean clear = ArenaSpec.verifySkyClearance(
            ox, oy, oz,
            (x, y, z) -> world.isBlockLoaded(new BlockPos(x, y, z)),
            (x, y, z) -> world.isAirBlock(new BlockPos(x, y, z))
        );
        if (!clear) {
            sendMsg(player, "⚠ 上方空間不足或區塊未完全載入（需要 23×14×23 淨空且高於地面 24 格），請移至空曠戶外後再輸入 /sr play！", TextFormatting.YELLOW);
            return;
        }

        st.returnX = player.posX;
        st.returnY = player.posY;
        st.returnZ = player.posZ;
        st.returnYaw = player.rotationYaw;
        st.returnPitch = player.rotationPitch;
        st.returnDim = player.dimension;
        st.hasReturnPos = true;

        int id = nextArenaId++;
        ArenaState newArena = new ArenaState(id, player.getUniqueID(), player.dimension, ox, oy, oz);
        arenas.put(id, newArena);

        buildArena(world, ox, oy, oz);
        BlockPos landing = new BlockPos(ox + ArenaSpec.LANDING_REL_X, oy + ArenaSpec.LANDING_REL_Y, oz + ArenaSpec.LANDING_REL_Z);
        if (world.getBlockState(landing).getBlock() != Blocks.WOOL || !world.isAirBlock(landing.up())) {
            clearArenaBlocks(world, newArena);
            arenas.remove(id);
            st.hasReturnPos = false;
            sendMsg(player, "⚠ 浮島落腳點異常，已清除並取消傳送以免跌落。", TextFormatting.YELLOW);
            return;
        }

        beginPlayerInArena(player, world, st, newArena);
    }

    private void beginPlayerInArena(EntityPlayerMP player, WorldServer world, PlayerState st, ArenaState a) {
        st.inArena = true;
        st.arenaId = a.arenaId;
        st.reactions = 0;
        st.kills = 0;
        st.wave = 1;
        clearBlessing(player, st);
        st.victoryCountdown = 0;
        giveKit(player, false);
        player.addPotionEffect(new PotionEffect(MobEffects.INSTANT_HEALTH, 1, 2, true, false));
        player.addPotionEffect(new PotionEffect(MobEffects.SATURATION, 20, 5, true, false));
        double tx = a.originX + ArenaSpec.LANDING_REL_X + 0.5;
        double ty = a.originY + ArenaSpec.LANDING_REL_Y + 1.0;
        double tz = a.originZ + ArenaSpec.LANDING_REL_Z + 0.5;
        player.connection.setPlayerLocation(tx, ty, tz, -90.0f, 0.0f);
        playSound(world, tx, ty, tz, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 0.9f, 1.0f);
        spawnWave(player, world, a, 1);
    }

    public void leaveArena(EntityPlayerMP player) {
        PlayerState st = getPlayerState(player);
        ArenaState a = getPlayerArena(st);
        if (!st.inArena || a == null) {
            TextComponentString idle = new TextComponentString("你目前不在浮島戰場中。點擊 ");
            idle.getStyle().setColor(TextFormatting.GRAY);
            idle.appendSibling(CommandSr.makeCmdButton("[▶ 立即試玩浮島戰場]", "/sr play", TextFormatting.GREEN, true, "傳送至霜焰斷橋浮島戰場"));
            player.sendMessage(idle);
            return;
        }
        if (!st.hasReturnPos) {
            sendMsg(player, "⚠ 找不到返回座標，已保留浮島以免跌落。", TextFormatting.YELLOW);
            return;
        }
        MinecraftServer server = player.server;
        WorldServer arenaWorld = server.getWorld(a.dimId);
        restoreArenaMarkers(server, a.arenaId);
        if (arenaWorld != null) {
            clearArenaEntities(arenaWorld, a);
            clearArenaBlocks(arenaWorld, a);
        }
        if (player.dimension != st.returnDim) {
            final double rx = st.returnX;
            final double ry = st.returnY;
            final double rz = st.returnZ;
            final float ryaw = st.returnYaw;
            final float rpitch = st.returnPitch;
            player.changeDimension(st.returnDim, new net.minecraftforge.common.util.ITeleporter() {
                @Override
                public void placeEntity(World world, Entity entity, float yaw) {
                    entity.setLocationAndAngles(rx, ry, rz, ryaw, rpitch);
                }
            });
        }
        player.connection.setPlayerLocation(st.returnX, st.returnY, st.returnZ, st.returnYaw, st.returnPitch);
        clearBlessing(player, st);
        arenas.remove(a.arenaId);
        st.inArena = false;
        st.arenaId = 0;
        st.wave = 0;
        st.victoryCountdown = 0;
        st.hasReturnPos = false;
        playSound(player.world, st.returnX, st.returnY, st.returnZ, SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.PLAYERS, 0.8f, 1.2f);
        sendMsg(player, "已清除浮島戰場並返回原位置。隨時輸入 /sr play 可再次開戰！", TextFormatting.GRAY);
    }

    private boolean areArenaCornersLoaded(World world, int ox, int oy, int oz) {
        return ArenaSpec.areCornersLoaded(ox, oy, oz, (x, y, z) -> world.isBlockLoaded(new BlockPos(x, y, z)));
    }

    @SuppressWarnings("deprecation")
    private IBlockState mapArenaBlock(ArenaSpec.BlockKind kind) {
        switch (kind) {
            case AIR: return Blocks.AIR.getDefaultState();
            case DIRT: return Blocks.DIRT.getStateFromMeta(0);
            case COARSE_DIRT: return Blocks.DIRT.getStateFromMeta(1);
            case STONE: return Blocks.STONE.getDefaultState();
            case STONE_BRICKS: return Blocks.STONEBRICK.getStateFromMeta(0);
            case MOSSY_STONE_BRICKS: return Blocks.STONEBRICK.getStateFromMeta(1);
            case GRASS_BLOCK: return Blocks.GRASS.getDefaultState();
            case MOSS_SURFACE: return Blocks.WOOL.getStateFromMeta(13);
            case SHORT_GRASS: return Blocks.TALLGRASS.getStateFromMeta(1);
            case TALL_GRASS: return Blocks.TALLGRASS.getStateFromMeta(2);
            case POPPY: return Blocks.RED_FLOWER.getDefaultState();
            case DANDELION: return Blocks.YELLOW_FLOWER.getDefaultState();
            case WATER: return Blocks.WATER.getDefaultState();
            case OAK_PLANKS: return Blocks.PLANKS.getStateFromMeta(0);
            case OAK_FENCE: return Blocks.OAK_FENCE.getDefaultState();
            case OAK_LOG: return Blocks.LOG.getStateFromMeta(0);
            case OAK_LEAVES: return Blocks.LEAVES.getDefaultState().withProperty(BlockLeaves.DECAYABLE, false);
            case OAK_STAIRS_EAST: return Blocks.OAK_STAIRS.getStateFromMeta(0);
            case LANTERN: return Blocks.GLOWSTONE.getDefaultState();
            case BOUNDARY_WALL: return Blocks.BARRIER.getDefaultState();
            default: return Blocks.AIR.getDefaultState();
        }
    }

    private void buildArena(WorldServer world, int ox, int oy, int oz) {
        for (ArenaSpec.RegionFill fill : ArenaSpec.FILLS) {
            IBlockState state = mapArenaBlock(fill.kind);
            for (int x = fill.x1; x <= fill.x2; x++) {
                for (int y = fill.y1; y <= fill.y2; y++) {
                    for (int z = fill.z1; z <= fill.z2; z++) {
                        world.setBlockState(new BlockPos(ox + x, oy + y, oz + z), state, 2);
                    }
                }
            }
        }
        for (ArenaSpec.SingleBlock sb : ArenaSpec.SINGLES) {
            world.setBlockState(new BlockPos(ox + sb.x, oy + sb.y, oz + sb.z), mapArenaBlock(sb.kind), 2);
        }
    }

    private void clearArenaBlocks(WorldServer world, ArenaState a) {
        IBlockState air = Blocks.AIR.getDefaultState();
        for (int x = ArenaSpec.MIN_X; x <= ArenaSpec.MAX_X; x++) {
            for (int y = ArenaSpec.MIN_Y; y <= ArenaSpec.MAX_Y; y++) {
                for (int z = ArenaSpec.MIN_Z; z <= ArenaSpec.MAX_Z; z++) {
                    BlockPos pos = new BlockPos(a.originX + x, a.originY + y, a.originZ + z);
                    if (world.isBlockLoaded(pos)) {
                        world.setBlockState(pos, air, 2);
                    }
                }
            }
        }
    }

    private void clearArenaEntities(WorldServer world, ArenaState a) {
        for (UUID mobId : a.mobIds) {
            Entity e = world.getEntityFromUuid(mobId);
            if (e != null) {
                world.removeEntity(e);
            }
            mobStatuses.remove(mobId);
        }
        a.mobIds.clear();
    }

    private void spawnWave(EntityPlayerMP player, WorldServer world, ArenaState a, int wave) {
        PlayerState st = getPlayerState(player);
        st.wave = wave;
        a.mobIds.clear();
        int ox = a.originX;
        int oy = a.originY;
        int oz = a.originZ;

        if (wave == 1) {
            sendTitle(player, "霜焰斷橋 · 第 1 波", TextFormatting.GOLD, "試試烈焰點燃草叢，或荊棘＋烈焰引爆");
            playSound(world, ox, oy, oz, SoundEvents.BLOCK_NOTE_PLING, SoundCategory.PLAYERS, 0.9f, 1.0f);
            spawnHusk(world, a, ox + 4.5, oy + 1, oz - 2.5, TextFormatting.YELLOW + "草野劫掠者", null);
            spawnHusk(world, a, ox + 4.5, oy + 1, oz + 3.5, TextFormatting.YELLOW + "草野劫掠者", null);
            spawnHusk(world, a, ox + 3.5, oy + 1, oz + 0.5, TextFormatting.GOLD + "橋頭前鋒", null);
            spawnHusk(world, a, ox + 5.5, oy + 1, oz + 2.5, TextFormatting.YELLOW + "草野劫掠者", null);
        } else if (wave == 2) {
            sendTitle(player, "第 2 波 · 高地齊射", TextFormatting.AQUA, "築牆擋箭，或以寒霜冰封河道突擊高台");
            st.blessingOfferReady = true;
            CommandSr.sendBlessingOffer(player);
            playSound(world, ox, oy, oz, SoundEvents.BLOCK_NOTE_PLING, SoundCategory.PLAYERS, 0.9f, 1.25f);
            spawnSkeleton(world, a, ox + 8.5, oy + 3, oz - 3.5, TextFormatting.AQUA + "高台射手");
            spawnSkeleton(world, a, ox + 8.5, oy + 3, oz + 4.5, TextFormatting.AQUA + "高台射手");
            spawnHusk(world, a, ox + 3.5, oy + 1, oz - 4.5, TextFormatting.GOLD + "渡河先鋒", null);
            spawnHusk(world, a, ox + 3.5, oy + 1, oz + 5.5, TextFormatting.GOLD + "渡河先鋒", null);
            spawnHusk(world, a, ox + 4.5, oy + 1, oz + 0.5, TextFormatting.GOLD + "碎橋重卒", null);
        } else if (wave == 3) {
            sendTitle(player, "第 3 波 · 暗影追獵者", TextFormatting.LIGHT_PURPLE, "活用元素反應擊破精英與護衛");
            st.blessingOfferReady = true;
            CommandSr.sendBlessingOffer(player);
            playSound(world, ox, oy, oz, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 0.65f, 1.15f);
            spawnBoss(world, a, ox + 8.5, oy + 3, oz + 0.5);
            spawnStray(world, a, ox + 7.5, oy + 3, oz - 3.5, TextFormatting.AQUA + "霜衛");
            spawnStray(world, a, ox + 7.5, oy + 3, oz + 4.5, TextFormatting.AQUA + "霜衛");
            spawnHusk(world, a, ox + 4.5, oy + 1, oz + 0.5, TextFormatting.RED + "焰衛", Items.STONE_SWORD);
        }
        a.prevMobCount = a.mobIds.size();
    }

    private void registerMob(ArenaState a, EntityLivingBase mob, String name) {
        mob.setCustomNameTag(name);
        mob.setAlwaysRenderNameTag(true);
        if (mob instanceof net.minecraft.entity.EntityLiving) {
            ((net.minecraft.entity.EntityLiving) mob).enablePersistence();
        }
        mob.addTag(SrConstants.TAG_ARENA_MOB);
        a.mobIds.add(mob.getUniqueID());
    }

    private void spawnHusk(WorldServer world, ArenaState a, double x, double y, double z, String name, net.minecraft.item.Item weapon) {
        EntityHusk mob = new EntityHusk(world);
        mob.setPosition(x, y, z);
        if (weapon != null) mob.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(weapon));
        registerMob(a, mob, name);
        world.spawnEntity(mob);
    }

    private void spawnSkeleton(WorldServer world, ArenaState a, double x, double y, double z, String name) {
        EntitySkeleton mob = new EntitySkeleton(world);
        mob.setPosition(x, y, z);
        mob.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        mob.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        registerMob(a, mob, name);
        world.spawnEntity(mob);
    }

    private void spawnStray(WorldServer world, ArenaState a, double x, double y, double z, String name) {
        EntityStray mob = new EntityStray(world);
        mob.setPosition(x, y, z);
        mob.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        mob.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        registerMob(a, mob, name);
        world.spawnEntity(mob);
    }

    private void spawnBoss(WorldServer world, ArenaState a, double x, double y, double z) {
        EntityWitherSkeleton boss = new EntityWitherSkeleton(world);
        boss.setPosition(x, y, z);
        boss.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        boss.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
        boss.setItemStackToSlot(EntityEquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
        boss.setGlowing(true);
        boss.addTag(SrConstants.TAG_BOSS);
        boss.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 2400, 0, true, false));
        registerMob(a, boss, TextFormatting.LIGHT_PURPLE + TextFormatting.BOLD.toString() + "暗影追獵者");
        world.spawnEntity(boss);
    }

    public void castRune(EntityPlayerMP player, String runeId) {
        PlayerState st = getPlayerState(player);
        if (st.cooldown > 0) {
            return;
        }
        st.cooldown = ElementalRules.effectiveCooldown(SrConstants.runeCooldownTicks(runeId), st.blessing);
        WorldServer world = player.getServerWorld();
        ArenaState ownerArena = getPlayerArena(st);
        boolean trackSafe = st.inArena || st.safeMode;
        boolean arenaOwned = st.inArena && ownerArena != null;
        int arenaId = arenaOwned ? ownerArena.arenaId : 0;

        if (SrConstants.RUNE_FLAME.equals(runeId)) {
            playSound(world, player.posX, player.posY, player.posZ, SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 0.9f, 1.0f);
            Vec3d hit = raycast(world, player, ElementalRules.MAX_RANGE_FLAME, EnumParticleTypes.FLAME, true, false);
            impactFlame(world, player, st, hit, trackSafe, arenaOwned, arenaId);
        } else if (SrConstants.RUNE_FROST.equals(runeId)) {
            playSound(world, player.posX, player.posY, player.posZ, SoundEvents.BLOCK_SNOW_BREAK, SoundCategory.PLAYERS, 0.8f, 1.2f);
            Vec3d hit = raycast(world, player, ElementalRules.MAX_RANGE_FROST, EnumParticleTypes.SNOW_SHOVEL, true, true);
            impactFrost(world, player, st, hit, trackSafe, arenaOwned, arenaId);
        } else if (SrConstants.RUNE_WALL.equals(runeId)) {
            Vec3d hit = raycast(world, player, ElementalRules.MAX_RANGE_WALL, EnumParticleTypes.END_ROD, false, false);
            impactWall(world, player, hit, trackSafe, arenaOwned, ownerArena);
        } else if (SrConstants.RUNE_VINE.equals(runeId)) {
            playSound(world, player.posX, player.posY, player.posZ, SoundEvents.BLOCK_GRASS_PLACE, SoundCategory.BLOCKS, 0.9f, 0.9f);
            Vec3d hit = raycast(world, player, ElementalRules.MAX_RANGE_VINE, EnumParticleTypes.VILLAGER_HAPPY, false, false);
            impactVine(world, player, hit, trackSafe, arenaOwned, arenaId);
        } else if (SrConstants.RUNE_RIFT.equals(runeId)) {
            playSound(world, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.PLAYERS, 0.9f, 0.85f);
            Vec3d hit = raycast(world, player, ElementalRules.MAX_RANGE_RIFT, EnumParticleTypes.CLOUD, false, false);
            impactRift(world, player, st, hit);
        }
    }

    private Vec3d raycast(WorldServer world, EntityPlayerMP player, int maxSteps, EnumParticleTypes particle, boolean stopOnWater, boolean stopOnFire) {
        Vec3d start = new Vec3d(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3d look = player.getLookVec();
        Vec3d last = start.add(look);
        for (int i = 1; i <= maxSteps; i++) {
            Vec3d p = start.add(look.x * i, look.y * i, look.z * i);
            last = p;
            world.spawnParticle(particle, p.x, p.y, p.z, 2, 0.08, 0.08, 0.08, 0.01);
            BlockPos bp = new BlockPos(p.x, p.y, p.z);
            if (!world.isBlockLoaded(bp)) {
                break;
            }
            IBlockState state = world.getBlockState(bp);
            Block block = state.getBlock();
            if (stopOnWater && isWater(state)) return p;
            if (stopOnFire && block == Blocks.FIRE) return p;
            if (!isPassable(state)) return p;
            AxisAlignedBB box = new AxisAlignedBB(p.x - 1.2, p.y - 1.2, p.z - 1.2, p.x + 1.2, p.y + 1.2, p.z + 1.2);
            List<EntityLivingBase> mobs = world.getEntitiesWithinAABB(EntityLivingBase.class, box, e -> !(e instanceof EntityPlayer));
            if (!mobs.isEmpty()) return p;
        }
        return last;
    }

    private void impactFlame(WorldServer world, EntityPlayerMP player, PlayerState st, Vec3d hit, boolean trackSafe, boolean arenaOwned, int arenaId) {
        world.spawnParticle(EnumParticleTypes.FLAME, hit.x, hit.y + 0.2, hit.z, 24, 0.7, 0.4, 0.7, 0.06);
        world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, hit.x, hit.y + 0.3, hit.z, 12, 0.5, 0.3, 0.5, 0.04);

        AxisAlignedBB comboBox = new AxisAlignedBB(hit.x - 3.2, hit.y - 2.0, hit.z - 3.2, hit.x + 3.2, hit.y + 2.5, hit.z + 3.2);
        for (EntityLivingBase mob : world.getEntitiesWithinAABB(EntityLivingBase.class, comboBox, e -> !(e instanceof EntityPlayer))) {
            MobStatus ms = getMobStatus(mob.getUniqueID());
            float fireBonus = st.blessing == SrConstants.BLESSING_WILDFIRE ? ElementalRules.BLESSING_WILDFIRE_BONUS : 0.0f;
            float totalDamage = 0.0f;
            DamageSource src = DamageSource.IN_FIRE;
            if (ElementalRules.shouldTriggerVineBurn(ms.vineTicks)) {
                ms.vineTicks = 0;
                totalDamage += ElementalRules.DMG_VINE_BURN + fireBonus;
                src = DamageSource.causeIndirectMagicDamage(player, player);
                world.spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL, mob.posX, mob.posY + 0.8, mob.posZ, 3, 0.4, 0.4, 0.4, 0.02);
                playSound(world, mob.posX, mob.posY, mob.posZ, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.HOSTILE, 0.8f, 1.3f);
                st.reactions += 1;
                sendMsg(player, "✦ 觸發反應：荊棘燃爆！", TextFormatting.GOLD);
            }
            if (mob.getDistanceSq(hit.x, hit.y, hit.z) <= 2.6 * 2.6) {
                totalDamage += ElementalRules.DMG_FLAME_HIT + fireBonus;
                ms.burnTicks = 80;
                ms.frostStacks = 0;
            }
            if (totalDamage > 0.0f) {
                mob.attackEntityFrom(src, totalDamage);
            }
        }

        BlockPos center = new BlockPos(hit.x, hit.y - 0.5, hit.z);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                handleFlameTile(world, player, st, center.add(dx, 0, dz), trackSafe, arenaOwned, arenaId);
                handleFlameTile(world, player, st, center.add(dx, 1, dz), trackSafe, arenaOwned, arenaId);
            }
        }
        igniteAt(world, new BlockPos(hit.x, hit.y, hit.z), trackSafe, arenaOwned, arenaId, 0);
    }

    private void handleFlameTile(WorldServer world, EntityPlayerMP player, PlayerState st, BlockPos pos, boolean trackSafe, boolean arenaOwned, int arenaId) {
        if (!world.isBlockLoaded(pos)) return;
        IBlockState state = world.getBlockState(pos);
        if (isWater(state)) {
            tracker.track(world.provider.getDimension(), pos.getX(), pos.getY(), pos.getZ(), SafeRestoreTracker.EntryKind.STEAM, state, ElementalRules.TIMER_STEAM, arenaOwned, arenaId, !trackSafe, 0);
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
            world.spawnParticle(EnumParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, 0.45, 0.45, 0.45, 0.03);
            playSound(world, pos.getX(), pos.getY(), pos.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.7f, 1.2f);
            st.reactions += 1;
        } else if (isMeltable(state)) {
            boolean wasTempIce = tracker.contains(world.provider.getDimension(), pos.getX(), pos.getY(), pos.getZ(), SafeRestoreTracker.EntryKind.ICE_TEMP);
            if (wasTempIce) {
                tracker.remove(world.provider.getDimension(), pos.getX(), pos.getY(), pos.getZ());
            } else if (trackSafe) {
                tracker.track(world.provider.getDimension(), pos.getX(), pos.getY(), pos.getZ(), SafeRestoreTracker.EntryKind.MELT_NATIVE, state, ElementalRules.TIMER_MELT, arenaOwned, arenaId, false, 0);
            }
            world.setBlockState(pos, Blocks.WATER.getDefaultState(), 3);
            world.spawnParticle(EnumParticleTypes.WATER_SPLASH, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 10, 0.35, 0.25, 0.35, 0.04);
            st.reactions += 1;
        } else if (isFlammable(state)) {
            igniteAt(world, pos, trackSafe, arenaOwned, arenaId, 0);
        }
    }

    private void igniteAt(WorldServer world, BlockPos pos, boolean trackSafe, boolean arenaOwned, int arenaId, int ring) {
        if (!world.isBlockLoaded(pos)) return;
        int dim = world.provider.getDimension();
        if (tracker.contains(dim, pos.getX(), pos.getY(), pos.getZ(), SafeRestoreTracker.EntryKind.FIRE)) return;
        IBlockState state = world.getBlockState(pos);
        if (isWater(state)) return;
        if (!isFlammable(state) && !(state.getBlock() == Blocks.AIR && !world.isAirBlock(pos.down()))) return;
        boolean overVine = tracker.contains(dim, pos.getX(), pos.getY(), pos.getZ(), SafeRestoreTracker.EntryKind.VINE);
        IBlockState orig = overVine ? Blocks.AIR.getDefaultState() : state;
        int ticks = ring == 0 ? ElementalRules.TIMER_FIRE_SEED : ElementalRules.TIMER_FIRE_CHILD;
        tracker.track(dim, pos.getX(), pos.getY(), pos.getZ(), SafeRestoreTracker.EntryKind.FIRE, orig, ticks, arenaOwned, arenaId, !trackSafe, ring);
        world.setBlockState(pos, Blocks.FIRE.getDefaultState(), 3);
    }

    private void impactFrost(WorldServer world, EntityPlayerMP player, PlayerState st, Vec3d hit, boolean trackSafe, boolean arenaOwned, int arenaId) {
        world.spawnParticle(EnumParticleTypes.SNOW_SHOVEL, hit.x, hit.y + 0.2, hit.z, 28, 0.9, 0.4, 0.9, 0.04);
        playSound(world, hit.x, hit.y, hit.z, SoundEvents.BLOCK_GLASS_PLACE, SoundCategory.BLOCKS, 0.9f, 1.3f);

        AxisAlignedBB box = new AxisAlignedBB(hit.x - 2.8, hit.y - 2.0, hit.z - 2.8, hit.x + 2.8, hit.y + 2.5, hit.z + 2.8);
        for (EntityLivingBase mob : world.getEntitiesWithinAABB(EntityLivingBase.class, box, e -> !(e instanceof EntityPlayer))) {
            MobStatus ms = getMobStatus(mob.getUniqueID());
            float frostBonus = st.blessing == SrConstants.BLESSING_PERMAFROST ? ElementalRules.BLESSING_PERMAFROST_BONUS : 0.0f;
            int freezeDur = st.blessing == SrConstants.BLESSING_PERMAFROST ? 120 : 80;
            float totalDamage = ElementalRules.DMG_FROST_HIT;
            DamageSource src = DamageSource.MAGIC;
            boolean shattered = false;
            if (ElementalRules.shouldTriggerShatter(ms.frostStacks)) {
                shattered = true;
                totalDamage += ElementalRules.DMG_SHATTER + frostBonus;
                src = DamageSource.causeIndirectMagicDamage(player, player);
                world.spawnParticle(EnumParticleTypes.CRIT, mob.posX, mob.posY + 1.0, mob.posZ, 16, 0.5, 0.5, 0.5, 0.1);
                playSound(world, mob.posX, mob.posY, mob.posZ, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, 1.0f, 1.4f);
                st.reactions += 1;
                sendMsg(player, "✦ 觸發反應：寒霜碎裂！", TextFormatting.AQUA);
            }
            mob.attackEntityFrom(src, totalDamage);
            if (shattered && st.blessing != SrConstants.BLESSING_PERMAFROST) {
                ms.frostStacks = 1;
            } else {
                ms.frostStacks += 1;
            }
            mob.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 80, 1, true, false));
            if (ms.frostStacks >= ElementalRules.FREEZE_STACK_THRESHOLD) {
                mob.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, freezeDur, 127, true, false));
                mob.addPotionEffect(new PotionEffect(MobEffects.MINING_FATIGUE, freezeDur, 127, true, false));
            }
        }

        BlockPos center = new BlockPos(hit.x, hit.y - 0.5, hit.z);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean isCenter = dx == 0 && dz == 0;
                handleFrostTile(world, st, center.add(dx, 0, dz), isCenter, trackSafe, arenaOwned, arenaId);
                handleFrostTile(world, st, center.add(dx, 1, dz), isCenter, trackSafe, arenaOwned, arenaId);
            }
        }
    }

    private void handleFrostTile(WorldServer world, PlayerState st, BlockPos pos, boolean isCenter, boolean trackSafe, boolean arenaOwned, int arenaId) {
        if (!world.isBlockLoaded(pos)) return;
        int dim = world.provider.getDimension();
        IBlockState state = world.getBlockState(pos);
        if (isWater(state)) {
            world.setBlockState(pos, Blocks.PACKED_ICE.getDefaultState(), 3);
            if (isCenter) st.reactions += 1;
            if (trackSafe) {
                tracker.track(dim, pos.getX(), pos.getY(), pos.getZ(), SafeRestoreTracker.EntryKind.ICE_TEMP, Blocks.WATER.getDefaultState(), ElementalRules.TIMER_ICE_TEMP, arenaOwned, arenaId, false, 0);
            }
        } else if (state.getBlock() == Blocks.FIRE) {
            SafeRestoreTracker.Entry<IBlockState> fireEntry = tracker.remove(dim, pos.getX(), pos.getY(), pos.getZ());
            if (fireEntry != null && !fireEntry.persistOpen && fireEntry.originalState != null) {
                world.setBlockState(pos, fireEntry.originalState, 3);
            } else {
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
            }
            world.spawnParticle(EnumParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.5, 0.4, 0.5, 0.03);
            playSound(world, pos.getX(), pos.getY(), pos.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.8f, 1.0f);
            st.reactions += 1;
        } else if (state.getBlock() == Blocks.MAGMA) {
            world.spawnParticle(EnumParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 10, 0.45, 0.45, 0.45, 0.03);
            st.reactions += 1;
        }
    }

    private void impactWall(WorldServer world, EntityPlayerMP player, Vec3d hit, boolean trackSafe, boolean arenaOwned, ArenaState ownerArena) {
        playSound(world, hit.x, hit.y, hit.z, SoundEvents.BLOCK_STONE_PLACE, SoundCategory.BLOCKS, 1.0f, 0.85f);
        world.spawnParticle(EnumParticleTypes.CLOUD, hit.x, hit.y + 1.0, hit.z, 14, 1.0, 0.8, 1.0, 0.03);
        BlockPos base = new BlockPos(hit.x, hit.y + 0.2, hit.z);
        int dim = world.provider.getDimension();
        int arenaId = arenaOwned && ownerArena != null ? ownerArena.arenaId : 0;
        for (ElementalRules.BlockCoord off : ElementalRules.buildWallOffsets(player.rotationYaw)) {
            BlockPos pos = base.add(off.x, off.y, off.z);
            if (!world.isBlockLoaded(pos)) continue;
            if (arenaOwned && ownerArena != null && !ArenaSpec.isInsideBounds(ownerArena.originX, ownerArena.originY, ownerArena.originZ, pos.getX(), pos.getY(), pos.getZ())) {
                continue;
            }
            if (tracker.contains(dim, pos.getX(), pos.getY(), pos.getZ(), SafeRestoreTracker.EntryKind.WALL)) continue;
            IBlockState curr = world.getBlockState(pos);
            if (curr.getBlock() == Blocks.AIR || isWater(curr)) {
                world.setBlockState(pos, Blocks.STONEBRICK.getDefaultState(), 3);
                if (trackSafe) {
                    tracker.track(dim, pos.getX(), pos.getY(), pos.getZ(), SafeRestoreTracker.EntryKind.WALL, curr, ElementalRules.TIMER_WALL, arenaOwned, arenaId, false, 0);
                }
            }
        }
    }

    private void impactVine(WorldServer world, EntityPlayerMP player, Vec3d hit, boolean trackSafe, boolean arenaOwned, int arenaId) {
        playSound(world, hit.x, hit.y, hit.z, SoundEvents.BLOCK_GRASS_PLACE, SoundCategory.BLOCKS, 1.0f, 0.8f);
        world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, hit.x, hit.y + 0.2, hit.z, 22, 0.9, 0.3, 0.9, 0.02);

        AxisAlignedBB box = new AxisAlignedBB(hit.x - 2.8, hit.y - 2.0, hit.z - 2.8, hit.x + 2.8, hit.y + 2.5, hit.z + 2.8);
        for (EntityLivingBase mob : world.getEntitiesWithinAABB(EntityLivingBase.class, box, e -> !(e instanceof EntityPlayer))) {
            MobStatus ms = getMobStatus(mob.getUniqueID());
            ms.vineTicks = ElementalRules.TIMER_VINE;
            mob.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 80, 3, true, false));
            mob.addPotionEffect(new PotionEffect(MobEffects.POISON, 80, 0, true, false));
        }

        BlockPos center = new BlockPos(hit.x, hit.y, hit.z);
        int dim = world.provider.getDimension();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos target = center.add(dx, 0, dz);
                if (!world.isBlockLoaded(target)) continue;
                if (world.isAirBlock(target) && !isPassable(world.getBlockState(target.down())) && !isWater(world.getBlockState(target.down()))) {
                    placeVineTile(world, dim, target, trackSafe, arenaOwned, arenaId);
                } else if (world.isAirBlock(target.up()) && !isPassable(world.getBlockState(target)) && !isWater(world.getBlockState(target))) {
                    placeVineTile(world, dim, target.up(), trackSafe, arenaOwned, arenaId);
                }
            }
        }
    }

    @SuppressWarnings("deprecation")
    private void placeVineTile(WorldServer world, int dim, BlockPos pos, boolean trackSafe, boolean arenaOwned, int arenaId) {
        if (tracker.contains(dim, pos.getX(), pos.getY(), pos.getZ(), SafeRestoreTracker.EntryKind.VINE)) return;
        world.setBlockState(pos, Blocks.CARPET.getStateFromMeta(13), 3);
        tracker.track(dim, pos.getX(), pos.getY(), pos.getZ(), SafeRestoreTracker.EntryKind.VINE, Blocks.AIR.getDefaultState(), ElementalRules.TIMER_VINE, arenaOwned, arenaId, !trackSafe, 0);
    }

    private void impactRift(WorldServer world, EntityPlayerMP player, PlayerState st, Vec3d hit) {
        world.spawnParticle(EnumParticleTypes.CLOUD, hit.x, hit.y + 0.4, hit.z, 20, 1.0, 0.5, 1.0, 0.08);
        Vec3d look = player.getLookVec();
        double horizLen = Math.sqrt(look.x * look.x + look.z * look.z);
        double dx = horizLen > 1e-4 ? look.x / horizLen : 1.0;
        double dz = horizLen > 1e-4 ? look.z / horizLen : 0.0;

        AxisAlignedBB box = new AxisAlignedBB(hit.x - 3.2, hit.y - 2.0, hit.z - 3.2, hit.x + 3.2, hit.y + 2.5, hit.z + 3.2);
        for (EntityLivingBase mob : world.getEntitiesWithinAABB(EntityLivingBase.class, box, e -> !(e instanceof EntityPlayer))) {
            MobStatus ms = getMobStatus(mob.getUniqueID());
            float totalDamage = ElementalRules.DMG_RIFT_HIT;
            ms.riftPushedTicks = 60;
            ms.riftStartY = mob.posY;

            float fireBonus = st.blessing == SrConstants.BLESSING_WILDFIRE ? ElementalRules.BLESSING_WILDFIRE_BONUS : 0.0f;
            if (ElementalRules.shouldTriggerVineBurn(ms.vineTicks)) {
                ms.vineTicks = 0;
                totalDamage += ElementalRules.DMG_VINE_BURN + fireBonus;
                world.spawnParticle(EnumParticleTypes.EXPLOSION_NORMAL, mob.posX, mob.posY + 0.8, mob.posZ, 3, 0.4, 0.4, 0.4, 0.02);
                st.reactions += 1;
                sendMsg(player, "✦ 雙重反應：界躍 × 荊棘燃爆！", TextFormatting.GOLD);
            } else if (ms.burnTicks > 0 || world.getBlockState(mob.getPosition()).getBlock() == Blocks.FIRE) {
                totalDamage += ElementalRules.DMG_RIFT_FIRE_BONUS + fireBonus;
                st.reactions += 1;
                sendMsg(player, "✦ 雙重反應：界躍助燃！", TextFormatting.GOLD);
            }

            // Note: Frostfire Crossing arena uses barrier perimeter blocks that trigger wall-slam.
            BlockPos ahead = new BlockPos(mob.posX + dx * 1.8, mob.posY + 0.5, mob.posZ + dz * 1.8);
            boolean hitSolid = world.isBlockLoaded(ahead) && (!isPassable(world.getBlockState(ahead)) || !isPassable(world.getBlockState(ahead.up())));
            if (hitSolid) {
                totalDamage += ElementalRules.DMG_RIFT_WALL_SLAM;
                mob.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 10, true, false));
                world.spawnParticle(EnumParticleTypes.CRIT, mob.posX, mob.posY + 0.8, mob.posZ, 12, 0.5, 0.5, 0.5, 0.1);
                playSound(world, mob.posX, mob.posY, mob.posZ, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 0.5f, 1.3f);
                st.reactions += 1;
                sendMsg(player, "✦ 觸發反應：界躍撞牆！", TextFormatting.LIGHT_PURPLE);
            } else {
                mob.addVelocity(dx * 1.15, 0.35, dz * 1.15);
                mob.velocityChanged = true;
            }
            // Apply combined damage once so hurtTime never swallows combo or wall-slam bonuses.
            mob.attackEntityFrom(DamageSource.causeIndirectMagicDamage(player, player), totalDamage);
        }
    }

    public void tick(MinecraftServer server) {
        tickCounter += 1;
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            PlayerState st = getPlayerState(player);
            if (st.cooldown > 0) st.cooldown -= 1;
            if (st.inArena) {
                player.sendStatusMessage(new TextComponentString(
                    TextFormatting.GRAY + "波次 " + TextFormatting.GOLD + TextFormatting.BOLD + st.wave +
                    TextFormatting.RESET + TextFormatting.GRAY + "/3  |  反應 " + TextFormatting.AQUA + TextFormatting.BOLD + st.reactions +
                    TextFormatting.RESET + TextFormatting.GRAY + "  |  擊敗 " + TextFormatting.GREEN + TextFormatting.BOLD + st.kills
                ), true);
            }
        }

        // Tick mob elemental statuses.
        Iterator<Map.Entry<UUID, MobStatus>> mobIt = mobStatuses.entrySet().iterator();
        while (mobIt.hasNext()) {
            Map.Entry<UUID, MobStatus> entry = mobIt.next();
            Entity e = server.getEntityFromUuid(entry.getKey());
            if (!(e instanceof EntityLivingBase) || e.isDead) {
                mobIt.remove();
                continue;
            }
            EntityLivingBase mob = (EntityLivingBase) e;
            MobStatus ms = entry.getValue();
            if (ms.burnTicks > 0) {
                ms.burnTicks -= 1;
                if (ms.burnTicks == 60 || ms.burnTicks == 40 || ms.burnTicks == 20) {
                    mob.attackEntityFrom(DamageSource.ON_FIRE, ElementalRules.DMG_BURN_TICK);
                }
            }
            if (ms.frostStacks >= ElementalRules.FREEZE_STACK_THRESHOLD && tickCounter % 10 == 0) {
                mob.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 25, 127, true, false));
                mob.addPotionEffect(new PotionEffect(MobEffects.MINING_FATIGUE, 25, 127, true, false));
            }
            if (ms.vineTicks > 0) ms.vineTicks -= 1;
            if (ms.riftPushedTicks > 0) {
                ms.riftPushedTicks -= 1;
                ArenaState mobArena = findArenaByMob(mob.getUniqueID());
                boolean arenaFall = mobArena != null && mob.dimension == mobArena.dimId && mob.posY < mobArena.originY - 1.5;
                boolean openWorldFall = (ms.riftStartY - mob.posY) >= 3.0;
                if (arenaFall || openWorldFall) {
                    mob.attackEntityFrom(DamageSource.OUT_OF_WORLD, ElementalRules.DMG_RIFT_CHASM);
                    ms.riftPushedTicks = 0;
                    if (mobArena != null && mobArena.ownerId != null) {
                        EntityPlayerMP owner = server.getPlayerList().getPlayerByUUID(mobArena.ownerId);
                        if (owner != null) {
                            getPlayerState(owner).reactions += 1;
                            sendMsg(owner, "✦ 觸發反應：界躍墜淵即殺！", TextFormatting.LIGHT_PURPLE);
                        }
                    }
                }
            }
            if (ms.burnTicks <= 0 && ms.vineTicks <= 0 && ms.frostStacks <= 0 && ms.riftPushedTicks <= 0) {
                mobIt.remove();
            }
        }

        // Tick temporary tile auras (fire burn refresh, vine snare refresh, steam cloud slowness).
        if (tickCounter % 5 == 0) {
            for (SafeRestoreTracker.Entry<IBlockState> entry : tracker.getActiveEntries()) {
                WorldServer world = server.getWorld(entry.pos.dimId);
                if (world == null) continue;
                BlockPos pos = new BlockPos(entry.pos.x, entry.pos.y, entry.pos.z);
                if (!world.isBlockLoaded(pos)) continue;
                double cx = entry.pos.x + 0.5;
                double cy = entry.pos.y + 0.5;
                double cz = entry.pos.z + 0.5;
                if (entry.kind == SafeRestoreTracker.EntryKind.STEAM) {
                    if (tickCounter % 10 == 0) {
                        world.spawnParticle(EnumParticleTypes.CLOUD, cx, cy, cz, 2, 0.4, 0.35, 0.4, 0.01);
                    }
                    AxisAlignedBB box = new AxisAlignedBB(cx - 1.5, cy - 1.0, cz - 1.5, cx + 1.5, cy + 1.5, cz + 1.5);
                    for (EntityLivingBase mob : world.getEntitiesWithinAABB(EntityLivingBase.class, box, e -> !(e instanceof EntityPlayer))) {
                        mob.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 20, 0, true, false));
                    }
                } else if (entry.kind == SafeRestoreTracker.EntryKind.FIRE) {
                    AxisAlignedBB box = new AxisAlignedBB(cx - 1.1, cy - 0.8, cz - 1.1, cx + 1.1, cy + 1.2, cz + 1.1);
                    for (EntityLivingBase mob : world.getEntitiesWithinAABB(EntityLivingBase.class, box, e -> !(e instanceof EntityPlayer))) {
                        MobStatus ms = getMobStatus(mob.getUniqueID());
                        if (ms.burnTicks <= 20) ms.burnTicks = 40;
                    }
                } else if (entry.kind == SafeRestoreTracker.EntryKind.VINE) {
                    AxisAlignedBB box = new AxisAlignedBB(cx - 1.1, cy - 0.8, cz - 1.1, cx + 1.1, cy + 1.2, cz + 1.1);
                    for (EntityLivingBase mob : world.getEntitiesWithinAABB(EntityLivingBase.class, box, e -> !(e instanceof EntityPlayer))) {
                        mob.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 2, true, false));
                        MobStatus ms = getMobStatus(mob.getUniqueID());
                        if (ms.vineTicks < 60) ms.vineTicks = 80;
                    }
                }
            }
        }

        // Tick temporary terrain restorations and wildfire ring spread.
        tracker.tick(new SafeRestoreTracker.RestoreCallback<IBlockState>() {
            @Override
            public void onSpreadFire(SafeRestoreTracker.Entry<IBlockState> entry) {
                WorldServer world = server.getWorld(entry.pos.dimId);
                if (world == null) return;
                for (ElementalRules.BlockCoord n : ElementalRules.getAdjacentSpreadNeighbors(entry.pos.x, entry.pos.y, entry.pos.z, entry.fireRing + 1)) {
                    BlockPos np = new BlockPos(n.x, n.y, n.z);
                    if (world.isBlockLoaded(np) && isFlammable(world.getBlockState(np))) {
                        igniteAt(world, np, !entry.persistOpen, entry.arenaOwned, entry.arenaId, n.ring);
                    }
                }
            }

            @Override
            public void onExpire(SafeRestoreTracker.Entry<IBlockState> entry) {
                restoreEntry(server, entry);
            }
        });

        // Tick each active arena independently (wave progression and 5s victory auto-return).
        List<ArenaState> snapshot = new java.util.ArrayList<ArenaState>(arenas.values());
        for (ArenaState a : snapshot) {
            if (!arenas.containsKey(a.arenaId)) continue;
            EntityPlayerMP owner = server.getPlayerList().getPlayerByUUID(a.ownerId);
            if (owner == null) continue;
            PlayerState st = getPlayerState(owner);
            WorldServer arenaWorld = server.getWorld(a.dimId);
            if (arenaWorld == null) continue;

            if (st.inArena && st.arenaId == a.arenaId && st.wave >= 1 && st.wave <= 3) {
                int alive = 0;
                for (UUID mobId : a.mobIds) {
                    Entity m = arenaWorld.getEntityFromUuid(mobId);
                    if (m != null && !m.isDead) alive += 1;
                }
                if (alive < a.prevMobCount) {
                    st.kills += (a.prevMobCount - alive);
                    a.prevMobCount = alive;
                }
                if (alive == 0) {
                    if (st.wave == 1) {
                        spawnWave(owner, arenaWorld, a, 2);
                    } else if (st.wave == 2) {
                        spawnWave(owner, arenaWorld, a, 3);
                    } else if (st.wave == 3) {
                        st.wave = 4;
                        st.victoryCountdown = SrConstants.VICTORY_RETURN_TICKS;
                        playSound(arenaWorld, owner.posX, owner.posY, owner.posZ, SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.9f, 1.1f);
                        sendTitle(owner, "★ 制霸浮島戰場！", TextFormatting.GOLD, "5 秒後自動清除戰場並返回原位");
                        CommandSr.sendVictory(owner);
                    }
                }
            } else if (st.inArena && st.arenaId == a.arenaId && st.wave == 4 && st.victoryCountdown > 0) {
                st.victoryCountdown -= 1;
                if (st.victoryCountdown == 0) {
                    leaveArena(owner);
                }
            }
        }
    }

    private void restoreEntry(MinecraftServer server, SafeRestoreTracker.Entry<IBlockState> entry) {
        WorldServer world = server.getWorld(entry.pos.dimId);
        if (world == null) return;
        BlockPos pos = new BlockPos(entry.pos.x, entry.pos.y, entry.pos.z);
        if (!world.isBlockLoaded(pos)) return;
        IBlockState curr = world.getBlockState(pos);

        if (entry.kind == SafeRestoreTracker.EntryKind.WALL && curr.getBlock() == Blocks.STONEBRICK) {
            world.setBlockState(pos, entry.originalState != null ? entry.originalState : Blocks.AIR.getDefaultState(), 3);
        } else if (entry.kind == SafeRestoreTracker.EntryKind.ICE_TEMP && (curr.getBlock() == Blocks.PACKED_ICE || curr.getBlock() == Blocks.ICE)) {
            world.setBlockState(pos, Blocks.WATER.getDefaultState(), 3);
        } else if (entry.kind == SafeRestoreTracker.EntryKind.STEAM && !entry.persistOpen && curr.getBlock() == Blocks.AIR) {
            world.setBlockState(pos, Blocks.WATER.getDefaultState(), 3);
        } else if (entry.kind == SafeRestoreTracker.EntryKind.VINE && !entry.persistOpen && curr.getBlock() == Blocks.CARPET) {
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        } else if (entry.kind == SafeRestoreTracker.EntryKind.FIRE && !entry.persistOpen) {
            if (curr.getBlock() == Blocks.FIRE || curr.getBlock() == Blocks.AIR) {
                world.setBlockState(pos, entry.originalState != null ? entry.originalState : Blocks.AIR.getDefaultState(), 3);
            }
        } else if (entry.kind == SafeRestoreTracker.EntryKind.MELT_NATIVE) {
            if (isWater(curr) || curr.getBlock() == Blocks.AIR) {
                world.setBlockState(pos, entry.originalState, 3);
            }
        }
    }

    private boolean isWater(IBlockState state) {
        return state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.FLOWING_WATER;
    }

    private boolean isPassable(IBlockState state) {
        Block b = state.getBlock();
        return b == Blocks.AIR || b == Blocks.TALLGRASS || b == Blocks.DOUBLE_PLANT ||
            b == Blocks.RED_FLOWER || b == Blocks.YELLOW_FLOWER || b == Blocks.SNOW_LAYER ||
            b == Blocks.CARPET || b == Blocks.VINE || state.getMaterial() == Material.AIR;
    }

    private boolean isFlammable(IBlockState state) {
        Block b = state.getBlock();
        return b == Blocks.TALLGRASS || b == Blocks.DOUBLE_PLANT || b == Blocks.LEAVES ||
            b == Blocks.LEAVES2 || b == Blocks.WOOL || b == Blocks.CARPET ||
            b == Blocks.VINE || b == Blocks.RED_FLOWER || b == Blocks.YELLOW_FLOWER;
    }

    private boolean isMeltable(IBlockState state) {
        Block b = state.getBlock();
        return b == Blocks.ICE || b == Blocks.PACKED_ICE || b == Blocks.FROSTED_ICE ||
            b == Blocks.SNOW_LAYER || b == Blocks.SNOW;
    }

    private void sendMsg(EntityPlayerMP player, String text, TextFormatting color) {
        TextComponentString msg = new TextComponentString(text);
        msg.getStyle().setColor(color);
        player.sendMessage(msg);
    }

    private void sendTitle(EntityPlayerMP player, String title, TextFormatting color, String subtitle) {
        TextComponentString t = new TextComponentString(title);
        t.getStyle().setColor(color).setBold(true);
        TextComponentString s = new TextComponentString(subtitle);
        s.getStyle().setColor(TextFormatting.GRAY);
        player.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.TITLE, t, 10, 50, 10));
        player.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.SUBTITLE, s, 10, 50, 10));
    }

    private void playSound(World world, double x, double y, double z, SoundEvent sound, SoundCategory cat, float vol, float pitch) {
        world.playSound(null, x, y, z, sound, cat, vol, pitch);
    }
}

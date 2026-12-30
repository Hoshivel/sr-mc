package com.hoshivel.srmc.forge1710;

import com.hoshivel.srmc.core.ArenaSpec;
import com.hoshivel.srmc.core.ElementalRules;
import com.hoshivel.srmc.core.SafeRestoreTracker;
import com.hoshivel.srmc.core.SrConstants;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S2APacketParticles;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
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
 * Full elemental terrain tactics and Frostfire Crossing 3-wave arena engine for Forge 1.7.10.
 */
public class TacticalEngine1710 {
    private static final class SavedBlock {
        final Block block;
        final int meta;

        SavedBlock(Block block, int meta) {
            this.block = block;
            this.meta = meta;
        }
    }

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
    private final SafeRestoreTracker<SavedBlock> tracker = new SafeRestoreTracker<SavedBlock>();
    private final Map<Integer, ArenaState> arenas = new HashMap<Integer, ArenaState>();
    private int nextArenaId = 1;
    private int hudTickCounter;

    public void reset() {
        players.clear();
        mobStatuses.clear();
        tracker.clear();
        arenas.clear();
        nextArenaId = 1;
        hudTickCounter = 0;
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
            for (SafeRestoreTracker.Entry<SavedBlock> entry : tracker.drainAll()) {
                restoreEntry(server, entry);
            }
            for (ArenaState a : arenas.values()) {
                WorldServer arenaWorld = server.worldServerForDimension(a.dimId);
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
        for (SafeRestoreTracker.Entry<SavedBlock> entry : tracker.drainArenaOwned(arenaId)) {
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
            MinecraftServer server = player.mcServer;
            WorldServer arenaWorld = server != null ? server.worldServerForDimension(a.dimId) : null;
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
            sendMsg(player, "✔ 開放世界地形保護已開啟：所有臨時地形會在數秒後自動復原。", EnumChatFormatting.GREEN);
        } else {
            sendMsg(player, "⚠ 開放世界地形保護已關閉：符印改造將保留（浮島戰場內仍自動復原）。", EnumChatFormatting.YELLOW);
        }
    }

    private void clearBlessing(EntityPlayerMP player, PlayerState st) {
        if (st.blessing == SrConstants.BLESSING_SWIFT) {
            player.removePotionEffect(Potion.moveSpeed.id);
        }
        st.blessing = SrConstants.BLESSING_NONE;
        st.blessingOfferReady = false;
    }

    public void pickBlessing(EntityPlayerMP player, int choice) {
        if (choice < 1 || choice > 3) {
            sendMsg(player, "用法：/sr pick <1|2|3>（1 野火增幅 / 2 永凍碎裂 / 3 疾風躍動）", EnumChatFormatting.YELLOW);
            return;
        }
        PlayerState st = getPlayerState(player);
        ArenaState activeArena = getPlayerArena(st);
        if (activeArena == null || !st.inArena || st.wave < 2 || !st.blessingOfferReady) {
            sendMsg(player, "⚠ 目前無可領取的波次祝福（需於浮島戰場第 2、3 波剛開始時選擇）。", EnumChatFormatting.YELLOW);
            return;
        }
        if (st.blessing == SrConstants.BLESSING_SWIFT && choice != SrConstants.BLESSING_SWIFT) {
            player.removePotionEffect(Potion.moveSpeed.id);
        }
        st.blessing = choice;
        st.blessingOfferReady = false;
        if (choice == SrConstants.BLESSING_SWIFT) {
            player.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 2400, 0, true));
        }
        player.worldObj.playSoundAtEntity(player, "random.levelup", 0.8f, 1.25f);
        sendMsg(
            player,
            "✦ 已選擇祝福【" + SrConstants.blessingDisplayName(choice) + "】：" + SrConstants.blessingDescription(choice),
            choice == SrConstants.BLESSING_WILDFIRE ? EnumChatFormatting.RED : (choice == SrConstants.BLESSING_PERMAFROST ? EnumChatFormatting.AQUA : EnumChatFormatting.GREEN)
        );
    }

    public void giveKit(EntityPlayerMP player, boolean notify) {
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            if (CommandSr.getRuneId(player.inventory.mainInventory[i]) != null) {
                player.inventory.mainInventory[i] = null;
            }
        }
        giveOrDrop(player, CommandSr.createRuneStack(SrConstants.RUNE_FLAME, EnumChatFormatting.GOLD));
        giveOrDrop(player, CommandSr.createRuneStack(SrConstants.RUNE_FROST, EnumChatFormatting.AQUA));
        giveOrDrop(player, CommandSr.createRuneStack(SrConstants.RUNE_WALL, EnumChatFormatting.GRAY));
        giveOrDrop(player, CommandSr.createRuneStack(SrConstants.RUNE_VINE, EnumChatFormatting.GREEN));
        giveOrDrop(player, CommandSr.createRuneStack(SrConstants.RUNE_RIFT, EnumChatFormatting.LIGHT_PURPLE));
        player.inventoryContainer.detectAndSendChanges();
        player.worldObj.playSoundAtEntity(player, "random.pop", 0.8f, 1.1f);
        if (notify) {
            sendMsg(player, "⚔ 已發放 5 枚元素符印（含界躍震退符印）！手持右鍵即可施放（預設開啟地形自動復原）。", EnumChatFormatting.AQUA);
        }
    }

    private void giveOrDrop(EntityPlayerMP player, ItemStack stack) {
        if (!player.inventory.addItemStackToInventory(stack)) {
            player.dropPlayerItemWithRandomChoice(stack, false);
        }
    }

    public void tryStartArena(EntityPlayerMP player) {
        PlayerState st = getPlayerState(player);
        WorldServer world = player.getServerForPlayer();
        ArenaState existing = getPlayerArena(st);

        if (existing != null && st.inArena) {
            WorldServer arenaWorld = player.mcServer.worldServerForDimension(existing.dimId);
            if (arenaWorld == null || !areArenaCornersLoaded(arenaWorld, existing.originX, existing.originY, existing.originZ)) {
                sendMsg(player, "⚠ 浮島戰場建立失敗（區塊未完全載入），已取消傳送以免跌落。", EnumChatFormatting.YELLOW);
                return;
            }
            restoreArenaMarkers(player.mcServer, existing.arenaId);
            clearArenaEntities(arenaWorld, existing);
            buildArena(arenaWorld, existing.originX, existing.originY, existing.originZ);
            beginPlayerInArena(player, arenaWorld, st, existing);
            return;
        }

        int ox = MathHelper.floor_double(player.posX);
        int oy = MathHelper.floor_double(player.posY) + ArenaSpec.ORIGIN_Y_OFFSET;
        int oz = MathHelper.floor_double(player.posZ);

        if (findOverlappingArena(player.dimension, ox, oy, oz) != null) {
            ChatComponentText busy = new ChatComponentText("⚠ 目前此區域已有另一場「霜焰斷橋」浮島戰場進行中，請移至遠處或等待結束後再開始（可先 ");
            busy.getChatStyle().setColor(EnumChatFormatting.YELLOW);
            busy.appendSibling(CommandSr.makeCmdButton("[⚔ 領取5元素符印]", "/sr kit", EnumChatFormatting.AQUA, true, "在當前位置自由試用 5 枚元素符印"));
            ChatComponentText end = new ChatComponentText(" ）。");
            end.getChatStyle().setColor(EnumChatFormatting.YELLOW);
            busy.appendSibling(end);
            player.addChatMessage(busy);
            return;
        }

        if (oy + ArenaSpec.MAX_Y >= world.getHeight() || oy + ArenaSpec.MIN_Y < 1) {
            sendMsg(player, "⚠ 上方空間不足（需要 23×14×23 淨空且高於地面 24 格），請移至空曠戶外後再輸入 /sr play！", EnumChatFormatting.YELLOW);
            return;
        }

        boolean clear = ArenaSpec.verifySkyClearance(
            ox, oy, oz,
            (x, y, z) -> world.blockExists(x, y, z),
            (x, y, z) -> world.isAirBlock(x, y, z)
        );
        if (!clear) {
            sendMsg(player, "⚠ 上方空間不足或區塊未完全載入（需要 23×14×23 淨空且高於地面 24 格），請移至空曠戶外後再輸入 /sr play！", EnumChatFormatting.YELLOW);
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
        int lx = ox + ArenaSpec.LANDING_REL_X;
        int ly = oy + ArenaSpec.LANDING_REL_Y;
        int lz = oz + ArenaSpec.LANDING_REL_Z;
        if (world.getBlock(lx, ly, lz) != Blocks.wool || !world.isAirBlock(lx, ly + 1, lz)) {
            clearArenaBlocks(world, newArena);
            arenas.remove(id);
            st.hasReturnPos = false;
            sendMsg(player, "⚠ 浮島落腳點異常，已清除並取消傳送以免跌落。", EnumChatFormatting.YELLOW);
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
        player.addPotionEffect(new PotionEffect(Potion.heal.id, 1, 2, true));
        player.addPotionEffect(new PotionEffect(Potion.field_76443_y.id, 20, 5, true));
        double tx = a.originX + ArenaSpec.LANDING_REL_X + 0.5;
        double ty = a.originY + ArenaSpec.LANDING_REL_Y + 1.0;
        double tz = a.originZ + ArenaSpec.LANDING_REL_Z + 0.5;
        player.playerNetServerHandler.setPlayerLocation(tx, ty, tz, -90.0f, 0.0f);
        world.playSoundAtEntity(player, "mob.endermen.portal", 0.9f, 1.0f);
        spawnWave(player, world, a, 1);
    }

    public void leaveArena(EntityPlayerMP player) {
        PlayerState st = getPlayerState(player);
        ArenaState a = getPlayerArena(st);
        if (!st.inArena || a == null) {
            ChatComponentText idle = new ChatComponentText("你目前不在浮島戰場中。點擊 ");
            idle.getChatStyle().setColor(EnumChatFormatting.GRAY);
            idle.appendSibling(CommandSr.makeCmdButton("[▶ 立即試玩浮島戰場]", "/sr play", EnumChatFormatting.GREEN, true, "傳送至霜焰斷橋浮島戰場"));
            player.addChatMessage(idle);
            return;
        }
        if (!st.hasReturnPos) {
            sendMsg(player, "⚠ 找不到返回座標，已保留浮島以免跌落。", EnumChatFormatting.YELLOW);
            return;
        }
        WorldServer arenaWorld = player.mcServer.worldServerForDimension(a.dimId);
        restoreArenaMarkers(player.mcServer, a.arenaId);
        if (arenaWorld != null) {
            clearArenaEntities(arenaWorld, a);
            clearArenaBlocks(arenaWorld, a);
        }
        if (player.dimension != st.returnDim) {
            WorldServer targetWorld = player.mcServer.worldServerForDimension(st.returnDim);
            if (targetWorld != null) {
                final double rx = st.returnX;
                final double ry = st.returnY;
                final double rz = st.returnZ;
                final float ryaw = st.returnYaw;
                final float rpitch = st.returnPitch;
                net.minecraft.world.Teleporter noOp = new net.minecraft.world.Teleporter(targetWorld) {
                    @Override
                    public void placeInPortal(Entity entity, double x, double y, double z, float yaw) {
                        entity.setLocationAndAngles(rx, ry, rz, ryaw, rpitch);
                        entity.motionX = 0.0;
                        entity.motionY = 0.0;
                        entity.motionZ = 0.0;
                    }

                    @Override
                    public boolean placeInExistingPortal(Entity entity, double x, double y, double z, float yaw) {
                        return true;
                    }

                    @Override
                    public boolean makePortal(Entity entity) {
                        return true;
                    }
                };
                player.mcServer.getConfigurationManager().transferPlayerToDimension(player, st.returnDim, noOp);
            }
        }
        player.playerNetServerHandler.setPlayerLocation(st.returnX, st.returnY, st.returnZ, st.returnYaw, st.returnPitch);
        clearBlessing(player, st);
        arenas.remove(a.arenaId);
        st.inArena = false;
        st.arenaId = 0;
        st.wave = 0;
        st.victoryCountdown = 0;
        st.hasReturnPos = false;
        player.worldObj.playSoundAtEntity(player, "mob.endermen.portal", 0.8f, 1.2f);
        sendMsg(player, "已清除浮島戰場並返回原位置。隨時輸入 /sr play 可再次開戰！", EnumChatFormatting.GRAY);
    }

    private boolean areArenaCornersLoaded(World world, int ox, int oy, int oz) {
        return ArenaSpec.areCornersLoaded(ox, oy, oz, (x, y, z) -> world.blockExists(x, y, z));
    }

    private SavedBlock mapArenaBlock(ArenaSpec.BlockKind kind) {
        switch (kind) {
            case AIR: return new SavedBlock(Blocks.air, 0);
            case DIRT: return new SavedBlock(Blocks.dirt, 0);
            case COARSE_DIRT: return new SavedBlock(Blocks.dirt, 1);
            case STONE: return new SavedBlock(Blocks.stone, 0);
            case STONE_BRICKS: return new SavedBlock(Blocks.stonebrick, 0);
            case MOSSY_STONE_BRICKS: return new SavedBlock(Blocks.stonebrick, 1);
            case GRASS_BLOCK: return new SavedBlock(Blocks.grass, 0);
            case MOSS_SURFACE: return new SavedBlock(Blocks.wool, 13);
            case SHORT_GRASS: return new SavedBlock(Blocks.tallgrass, 1);
            case TALL_GRASS: return new SavedBlock(Blocks.tallgrass, 2);
            case POPPY: return new SavedBlock(Blocks.red_flower, 0);
            case DANDELION: return new SavedBlock(Blocks.yellow_flower, 0);
            case WATER: return new SavedBlock(Blocks.water, 0);
            case OAK_PLANKS: return new SavedBlock(Blocks.planks, 0);
            case OAK_FENCE: return new SavedBlock(Blocks.fence, 0);
            case OAK_LOG: return new SavedBlock(Blocks.log, 0);
            case OAK_LEAVES: return new SavedBlock(Blocks.leaves, 4); // non-decay bit
            case OAK_STAIRS_EAST: return new SavedBlock(Blocks.oak_stairs, 0);
            case LANTERN: return new SavedBlock(Blocks.glowstone, 0);
            case BOUNDARY_WALL: return new SavedBlock(Blocks.air, 0); // 1.7.10 has no Barrier; clamp in tick()
            default: return new SavedBlock(Blocks.air, 0);
        }
    }

    private void buildArena(WorldServer world, int ox, int oy, int oz) {
        for (ArenaSpec.RegionFill fill : ArenaSpec.FILLS) {
            SavedBlock sb = mapArenaBlock(fill.kind);
            for (int x = fill.x1; x <= fill.x2; x++) {
                for (int y = fill.y1; y <= fill.y2; y++) {
                    for (int z = fill.z1; z <= fill.z2; z++) {
                        world.setBlock(ox + x, oy + y, oz + z, sb.block, sb.meta, 2);
                    }
                }
            }
        }
        // Low parapet ring (1.7.10 lacks Barrier blocks) paired with soft perimeter clamping in tick().
        for (int i = -10; i <= 10; i++) {
            if (Math.abs(i) == 10) continue; // Keep corner stone pillars intact
            world.setBlock(ox + i, oy + 1, oz - 10, Blocks.stone_brick_stairs, 0, 2);
            world.setBlock(ox + i, oy + 1, oz + 10, Blocks.stone_brick_stairs, 0, 2);
            world.setBlock(ox - 10, oy + 1, oz + i, Blocks.stone_brick_stairs, 0, 2);
            world.setBlock(ox + 10, oy + 1, oz + i, Blocks.stone_brick_stairs, 0, 2);
        }
        for (ArenaSpec.SingleBlock s : ArenaSpec.SINGLES) {
            SavedBlock sb = mapArenaBlock(s.kind);
            world.setBlock(ox + s.x, oy + s.y, oz + s.z, sb.block, sb.meta, 2);
        }
    }

    private void clearArenaBlocks(WorldServer world, ArenaState a) {
        for (int x = ArenaSpec.MIN_X; x <= ArenaSpec.MAX_X; x++) {
            for (int y = ArenaSpec.MIN_Y; y <= ArenaSpec.MAX_Y; y++) {
                for (int z = ArenaSpec.MIN_Z; z <= ArenaSpec.MAX_Z; z++) {
                    int wx = a.originX + x;
                    int wy = a.originY + y;
                    int wz = a.originZ + z;
                    if (world.blockExists(wx, wy, wz)) {
                        world.setBlock(wx, wy, wz, Blocks.air, 0, 2);
                    }
                }
            }
        }
    }

    private Entity findEntityByUuid(WorldServer world, UUID id) {
        for (Object obj : world.loadedEntityList) {
            Entity e = (Entity) obj;
            if (id.equals(e.getUniqueID())) {
                return e;
            }
        }
        return null;
    }

    private void clearArenaEntities(WorldServer world, ArenaState a) {
        for (UUID mobId : a.mobIds) {
            Entity e = findEntityByUuid(world, mobId);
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
            sendMsg(player, "=== 霜焰斷橋 · 第 1 波 ===", EnumChatFormatting.GOLD);
            sendMsg(player, "試試烈焰點燃草叢，或荊棘＋烈焰引爆", EnumChatFormatting.GRAY);
            world.playSoundAtEntity(player, "note.pling", 0.9f, 1.0f);
            spawnZombie(world, a, ox + 4.5, oy + 1, oz - 2.5, EnumChatFormatting.YELLOW + "草野劫掠者", null);
            spawnZombie(world, a, ox + 4.5, oy + 1, oz + 3.5, EnumChatFormatting.YELLOW + "草野劫掠者", null);
            spawnZombie(world, a, ox + 3.5, oy + 1, oz + 0.5, EnumChatFormatting.GOLD + "橋頭前鋒", null);
            spawnZombie(world, a, ox + 5.5, oy + 1, oz + 2.5, EnumChatFormatting.YELLOW + "草野劫掠者", null);
        } else if (wave == 2) {
            sendMsg(player, "=== 第 2 波 · 高地齊射 ===", EnumChatFormatting.AQUA);
            sendMsg(player, "築牆擋箭，或以寒霜冰封河道突擊高台", EnumChatFormatting.GRAY);
            st.blessingOfferReady = true;
            CommandSr.sendBlessingOffer(player);
            world.playSoundAtEntity(player, "note.pling", 0.9f, 1.25f);
            spawnSkeleton(world, a, ox + 8.5, oy + 3, oz - 3.5, EnumChatFormatting.AQUA + "高台射手", 0);
            spawnSkeleton(world, a, ox + 8.5, oy + 3, oz + 4.5, EnumChatFormatting.AQUA + "高台射手", 0);
            spawnZombie(world, a, ox + 3.5, oy + 1, oz - 4.5, EnumChatFormatting.GOLD + "渡河先鋒", null);
            spawnZombie(world, a, ox + 3.5, oy + 1, oz + 5.5, EnumChatFormatting.GOLD + "渡河先鋒", null);
            spawnZombie(world, a, ox + 4.5, oy + 1, oz + 0.5, EnumChatFormatting.GOLD + "碎橋重卒", null);
        } else if (wave == 3) {
            sendMsg(player, "=== 第 3 波 · 暗影追獵者 ===", EnumChatFormatting.LIGHT_PURPLE);
            sendMsg(player, "活用元素反應擊破精英與護衛", EnumChatFormatting.GRAY);
            st.blessingOfferReady = true;
            CommandSr.sendBlessingOffer(player);
            world.playSoundAtEntity(player, "mob.wither.spawn", 0.65f, 1.15f);
            spawnBoss(world, a, ox + 8.5, oy + 3, oz + 0.5);
            spawnSkeleton(world, a, ox + 7.5, oy + 3, oz - 3.5, EnumChatFormatting.AQUA + "霜衛", 0);
            spawnSkeleton(world, a, ox + 7.5, oy + 3, oz + 4.5, EnumChatFormatting.AQUA + "霜衛", 0);
            spawnZombie(world, a, ox + 4.5, oy + 1, oz + 0.5, EnumChatFormatting.RED + "焰衛", Items.stone_sword);
        }
        a.prevMobCount = a.mobIds.size();
    }

    private void registerMob(ArenaState a, EntityLiving mob, String name) {
        mob.setCustomNameTag(name);
        mob.setAlwaysRenderNameTag(true);
        mob.func_110163_bv(); // enablePersistence in 1.7.10
        a.mobIds.add(mob.getUniqueID());
    }

    private void spawnZombie(WorldServer world, ArenaState a, double x, double y, double z, String name, Item weapon) {
        EntityZombie mob = new EntityZombie(world);
        mob.setPosition(x, y, z);
        if (weapon != null) mob.setCurrentItemOrArmor(0, new ItemStack(weapon));
        mob.setCurrentItemOrArmor(4, new ItemStack(Items.leather_helmet)); // Prevent daytime burning
        registerMob(a, mob, name);
        world.spawnEntityInWorld(mob);
    }

    private void spawnSkeleton(WorldServer world, ArenaState a, double x, double y, double z, String name, int skeletonType) {
        EntitySkeleton mob = new EntitySkeleton(world);
        mob.setSkeletonType(skeletonType);
        mob.setPosition(x, y, z);
        mob.setCurrentItemOrArmor(0, new ItemStack(Items.bow));
        mob.setCurrentItemOrArmor(4, new ItemStack(Items.iron_helmet));
        registerMob(a, mob, name);
        world.spawnEntityInWorld(mob);
    }

    private void spawnBoss(WorldServer world, ArenaState a, double x, double y, double z) {
        EntitySkeleton boss = new EntitySkeleton(world);
        boss.setSkeletonType(1); // Wither Skeleton in 1.7.10
        boss.setPosition(x, y, z);
        boss.setCurrentItemOrArmor(0, new ItemStack(Items.iron_sword));
        boss.setCurrentItemOrArmor(4, new ItemStack(Items.golden_helmet));
        boss.setCurrentItemOrArmor(3, new ItemStack(Items.chainmail_chestplate));
        boss.addPotionEffect(new PotionEffect(Potion.resistance.id, 2400, 0, true));
        registerMob(a, boss, EnumChatFormatting.LIGHT_PURPLE + EnumChatFormatting.BOLD.toString() + "暗影追獵者");
        world.spawnEntityInWorld(boss);
    }

    public void castRune(EntityPlayerMP player, String runeId) {
        PlayerState st = getPlayerState(player);
        if (st.cooldown > 0) {
            return;
        }
        st.cooldown = ElementalRules.effectiveCooldown(SrConstants.runeCooldownTicks(runeId), st.blessing);
        WorldServer world = player.getServerForPlayer();
        ArenaState ownerArena = getPlayerArena(st);
        boolean trackSafe = st.inArena || st.safeMode;
        boolean arenaOwned = st.inArena && ownerArena != null;
        int arenaId = arenaOwned ? ownerArena.arenaId : 0;

        if (SrConstants.RUNE_FLAME.equals(runeId)) {
            world.playSoundAtEntity(player, "mob.ghast.fireball", 0.7f, 1.1f);
            Vec3 hit = raycast(world, player, ElementalRules.MAX_RANGE_FLAME, "flame", true, false);
            impactFlame(world, player, st, hit, trackSafe, arenaOwned, arenaId);
        } else if (SrConstants.RUNE_FROST.equals(runeId)) {
            world.playSoundAtEntity(player, "dig.snow", 0.9f, 1.2f);
            Vec3 hit = raycast(world, player, ElementalRules.MAX_RANGE_FROST, "snowshovel", true, true);
            impactFrost(world, player, st, hit, trackSafe, arenaOwned, arenaId);
        } else if (SrConstants.RUNE_WALL.equals(runeId)) {
            Vec3 hit = raycast(world, player, ElementalRules.MAX_RANGE_WALL, "crit", false, false);
            impactWall(world, player, hit, trackSafe, arenaOwned, ownerArena);
        } else if (SrConstants.RUNE_VINE.equals(runeId)) {
            world.playSoundAtEntity(player, "dig.grass", 0.9f, 0.9f);
            Vec3 hit = raycast(world, player, ElementalRules.MAX_RANGE_VINE, "happyVillager", false, false);
            impactVine(world, player, hit, trackSafe, arenaOwned, arenaId);
        } else if (SrConstants.RUNE_RIFT.equals(runeId)) {
            world.playSoundAtEntity(player, "random.explode", 0.55f, 1.5f);
            Vec3 hit = raycast(world, player, ElementalRules.MAX_RANGE_RIFT, "cloud", false, false);
            impactRift(world, player, st, hit);
        }
    }

    @SuppressWarnings("unchecked")
    private Vec3 raycast(WorldServer world, EntityPlayerMP player, int maxSteps, String particle, boolean stopOnWater, boolean stopOnFire) {
        Vec3 start = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3 look = player.getLookVec();
        Vec3 last = start.addVector(look.xCoord, look.yCoord, look.zCoord);
        for (int i = 1; i <= maxSteps; i++) {
            Vec3 p = start.addVector(look.xCoord * i, look.yCoord * i, look.zCoord * i);
            last = p;
            spawnParticle(world, particle, p.xCoord, p.yCoord, p.zCoord, 2, 0.08f, 0.08f, 0.08f, 0.01f);
            int bx = MathHelper.floor_double(p.xCoord);
            int by = MathHelper.floor_double(p.yCoord);
            int bz = MathHelper.floor_double(p.zCoord);
            if (!world.blockExists(bx, by, bz)) {
                break;
            }
            Block block = world.getBlock(bx, by, bz);
            if (stopOnWater && isWater(block)) return p;
            if (stopOnFire && block == Blocks.fire) return p;
            if (!isPassable(block)) return p;
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(p.xCoord - 1.2, p.yCoord - 1.2, p.zCoord - 1.2, p.xCoord + 1.2, p.yCoord + 1.2, p.zCoord + 1.2);
            List<EntityLivingBase> mobs = world.getEntitiesWithinAABB(EntityLivingBase.class, box);
            for (EntityLivingBase m : mobs) {
                if (!(m instanceof EntityPlayer)) return p;
            }
        }
        return last;
    }

    @SuppressWarnings("unchecked")
    private void impactFlame(WorldServer world, EntityPlayerMP player, PlayerState st, Vec3 hit, boolean trackSafe, boolean arenaOwned, int arenaId) {
        spawnParticle(world, "flame", hit.xCoord, hit.yCoord + 0.2, hit.zCoord, 24, 0.7f, 0.4f, 0.7f, 0.06f);
        spawnParticle(world, "smoke", hit.xCoord, hit.yCoord + 0.3, hit.zCoord, 12, 0.5f, 0.3f, 0.5f, 0.04f);

        AxisAlignedBB comboBox = AxisAlignedBB.getBoundingBox(hit.xCoord - 3.2, hit.yCoord - 2.0, hit.zCoord - 3.2, hit.xCoord + 3.2, hit.yCoord + 2.5, hit.zCoord + 3.2);
        List<EntityLivingBase> mobs = world.getEntitiesWithinAABB(EntityLivingBase.class, comboBox);
        for (EntityLivingBase mob : mobs) {
            if (mob instanceof EntityPlayer) continue;
            MobStatus ms = getMobStatus(mob.getUniqueID());
            float fireBonus = st.blessing == SrConstants.BLESSING_WILDFIRE ? ElementalRules.BLESSING_WILDFIRE_BONUS : 0.0f;
            float totalDamage = 0.0f;
            DamageSource src = DamageSource.inFire;
            if (ElementalRules.shouldTriggerVineBurn(ms.vineTicks)) {
                ms.vineTicks = 0;
                totalDamage += ElementalRules.DMG_VINE_BURN + fireBonus;
                src = DamageSource.causeIndirectMagicDamage(player, player);
                spawnParticle(world, "explode", mob.posX, mob.posY + 0.8, mob.posZ, 3, 0.4f, 0.4f, 0.4f, 0.02f);
                world.playSoundAtEntity(mob, "random.explode", 0.7f, 1.3f);
                st.reactions += 1;
                sendMsg(player, "✦ 觸發反應：荊棘燃爆！", EnumChatFormatting.GOLD);
            }
            if (mob.getDistanceSq(hit.xCoord, hit.yCoord, hit.zCoord) <= 2.6 * 2.6) {
                totalDamage += ElementalRules.DMG_FLAME_HIT + fireBonus;
                ms.burnTicks = 80;
                ms.frostStacks = 0;
            }
            if (totalDamage > 0.0f) {
                mob.attackEntityFrom(src, totalDamage);
            }
        }

        int cx = MathHelper.floor_double(hit.xCoord);
        int cy = MathHelper.floor_double(hit.yCoord - 0.5);
        int cz = MathHelper.floor_double(hit.zCoord);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                handleFlameTile(world, st, cx + dx, cy, cz + dz, trackSafe, arenaOwned, arenaId);
                handleFlameTile(world, st, cx + dx, cy + 1, cz + dz, trackSafe, arenaOwned, arenaId);
            }
        }
        igniteAt(world, MathHelper.floor_double(hit.xCoord), MathHelper.floor_double(hit.yCoord), MathHelper.floor_double(hit.zCoord), trackSafe, arenaOwned, arenaId, 0);
    }

    private void handleFlameTile(WorldServer world, PlayerState st, int x, int y, int z, boolean trackSafe, boolean arenaOwned, int arenaId) {
        if (!world.blockExists(x, y, z)) return;
        Block b = world.getBlock(x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        int dim = world.provider.dimensionId;
        if (isWater(b)) {
            tracker.track(dim, x, y, z, SafeRestoreTracker.EntryKind.STEAM, new SavedBlock(b, meta), ElementalRules.TIMER_STEAM, arenaOwned, arenaId, !trackSafe, 0);
            world.setBlock(x, y, z, Blocks.air, 0, 3);
            spawnParticle(world, "cloud", x + 0.5, y + 0.5, z + 0.5, 10, 0.45f, 0.45f, 0.45f, 0.03f);
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.fizz", 0.7f, 1.2f);
            st.reactions += 1;
        } else if (isMeltable(b)) {
            boolean wasTempIce = tracker.contains(dim, x, y, z, SafeRestoreTracker.EntryKind.ICE_TEMP);
            if (wasTempIce) {
                tracker.remove(dim, x, y, z);
            } else if (trackSafe) {
                tracker.track(dim, x, y, z, SafeRestoreTracker.EntryKind.MELT_NATIVE, new SavedBlock(b, meta), ElementalRules.TIMER_MELT, arenaOwned, arenaId, false, 0);
            }
            world.setBlock(x, y, z, Blocks.water, 0, 3);
            spawnParticle(world, "splash", x + 0.5, y + 0.6, z + 0.5, 10, 0.35f, 0.25f, 0.35f, 0.04f);
            st.reactions += 1;
        } else if (isFlammable(b)) {
            igniteAt(world, x, y, z, trackSafe, arenaOwned, arenaId, 0);
        }
    }

    private void igniteAt(WorldServer world, int x, int y, int z, boolean trackSafe, boolean arenaOwned, int arenaId, int ring) {
        if (!world.blockExists(x, y, z)) return;
        int dim = world.provider.dimensionId;
        if (tracker.contains(dim, x, y, z, SafeRestoreTracker.EntryKind.FIRE)) return;
        Block b = world.getBlock(x, y, z);
        if (isWater(b)) return;
        if (!isFlammable(b) && !(b == Blocks.air && !world.isAirBlock(x, y - 1, z))) return;
        int meta = world.getBlockMetadata(x, y, z);
        boolean overVine = tracker.contains(dim, x, y, z, SafeRestoreTracker.EntryKind.VINE);
        SavedBlock orig = overVine ? new SavedBlock(Blocks.air, 0) : new SavedBlock(b, meta);
        int ticks = ring == 0 ? ElementalRules.TIMER_FIRE_SEED : ElementalRules.TIMER_FIRE_CHILD;
        tracker.track(dim, x, y, z, SafeRestoreTracker.EntryKind.FIRE, orig, ticks, arenaOwned, arenaId, !trackSafe, ring);
        world.setBlock(x, y, z, Blocks.fire, 0, 3);
    }

    @SuppressWarnings("unchecked")
    private void impactFrost(WorldServer world, EntityPlayerMP player, PlayerState st, Vec3 hit, boolean trackSafe, boolean arenaOwned, int arenaId) {
        spawnParticle(world, "snowshovel", hit.xCoord, hit.yCoord + 0.2, hit.zCoord, 28, 0.9f, 0.4f, 0.9f, 0.04f);
        world.playSoundEffect(hit.xCoord, hit.yCoord, hit.zCoord, "dig.glass", 0.9f, 1.3f);

        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(hit.xCoord - 2.8, hit.yCoord - 2.0, hit.zCoord - 2.8, hit.xCoord + 2.8, hit.yCoord + 2.5, hit.zCoord + 2.8);
        List<EntityLivingBase> mobs = world.getEntitiesWithinAABB(EntityLivingBase.class, box);
        for (EntityLivingBase mob : mobs) {
            if (mob instanceof EntityPlayer) continue;
            MobStatus ms = getMobStatus(mob.getUniqueID());
            float frostBonus = st.blessing == SrConstants.BLESSING_PERMAFROST ? ElementalRules.BLESSING_PERMAFROST_BONUS : 0.0f;
            int freezeDur = st.blessing == SrConstants.BLESSING_PERMAFROST ? 120 : 80;
            float totalDamage = ElementalRules.DMG_FROST_HIT;
            DamageSource src = DamageSource.magic;
            boolean shattered = false;
            if (ElementalRules.shouldTriggerShatter(ms.frostStacks)) {
                shattered = true;
                totalDamage += ElementalRules.DMG_SHATTER + frostBonus;
                src = DamageSource.causeIndirectMagicDamage(player, player);
                spawnParticle(world, "crit", mob.posX, mob.posY + 1.0, mob.posZ, 16, 0.5f, 0.5f, 0.5f, 0.1f);
                world.playSoundEffect(mob.posX, mob.posY, mob.posZ, "random.glass", 1.0f, 1.4f);
                st.reactions += 1;
                sendMsg(player, "✦ 觸發反應：寒霜碎裂！", EnumChatFormatting.AQUA);
            }
            mob.attackEntityFrom(src, totalDamage);
            if (shattered && st.blessing != SrConstants.BLESSING_PERMAFROST) {
                ms.frostStacks = 1;
            } else {
                ms.frostStacks += 1;
            }
            mob.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 80, 1, true));
            if (ms.frostStacks >= ElementalRules.FREEZE_STACK_THRESHOLD) {
                mob.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, freezeDur, 127, true));
                mob.addPotionEffect(new PotionEffect(Potion.digSlowdown.id, freezeDur, 127, true));
            }
        }

        int cx = MathHelper.floor_double(hit.xCoord);
        int cy = MathHelper.floor_double(hit.yCoord - 0.5);
        int cz = MathHelper.floor_double(hit.zCoord);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean isCenter = dx == 0 && dz == 0;
                handleFrostTile(world, st, cx + dx, cy, cz + dz, isCenter, trackSafe, arenaOwned, arenaId);
                handleFrostTile(world, st, cx + dx, cy + 1, cz + dz, isCenter, trackSafe, arenaOwned, arenaId);
            }
        }
    }

    private void handleFrostTile(WorldServer world, PlayerState st, int x, int y, int z, boolean isCenter, boolean trackSafe, boolean arenaOwned, int arenaId) {
        if (!world.blockExists(x, y, z)) return;
        int dim = world.provider.dimensionId;
        Block b = world.getBlock(x, y, z);
        if (isWater(b)) {
            world.setBlock(x, y, z, Blocks.packed_ice, 0, 3);
            if (isCenter) st.reactions += 1;
            if (trackSafe) {
                tracker.track(dim, x, y, z, SafeRestoreTracker.EntryKind.ICE_TEMP, new SavedBlock(Blocks.water, 0), ElementalRules.TIMER_ICE_TEMP, arenaOwned, arenaId, false, 0);
            }
        } else if (b == Blocks.fire) {
            SafeRestoreTracker.Entry<SavedBlock> fireEntry = tracker.remove(dim, x, y, z);
            if (fireEntry != null && !fireEntry.persistOpen && fireEntry.originalState != null) {
                world.setBlock(x, y, z, fireEntry.originalState.block, fireEntry.originalState.meta, 3);
            } else {
                world.setBlock(x, y, z, Blocks.air, 0, 3);
            }
            spawnParticle(world, "cloud", x + 0.5, y + 0.5, z + 0.5, 12, 0.5f, 0.4f, 0.5f, 0.03f);
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.fizz", 0.8f, 1.0f);
            st.reactions += 1;
        }
    }

    private void impactWall(WorldServer world, EntityPlayerMP player, Vec3 hit, boolean trackSafe, boolean arenaOwned, ArenaState ownerArena) {
        world.playSoundEffect(hit.xCoord, hit.yCoord, hit.zCoord, "dig.stone", 1.0f, 0.85f);
        spawnParticle(world, "cloud", hit.xCoord, hit.yCoord + 1.0, hit.zCoord, 14, 1.0f, 0.8f, 1.0f, 0.03f);
        int bx = MathHelper.floor_double(hit.xCoord);
        int by = MathHelper.floor_double(hit.yCoord + 0.2);
        int bz = MathHelper.floor_double(hit.zCoord);
        int dim = world.provider.dimensionId;
        int arenaId = arenaOwned && ownerArena != null ? ownerArena.arenaId : 0;
        for (ElementalRules.BlockCoord off : ElementalRules.buildWallOffsets(player.rotationYaw)) {
            int x = bx + off.x;
            int y = by + off.y;
            int z = bz + off.z;
            if (!world.blockExists(x, y, z)) continue;
            if (arenaOwned && ownerArena != null && !ArenaSpec.isInsideBounds(ownerArena.originX, ownerArena.originY, ownerArena.originZ, x, y, z)) {
                continue;
            }
            if (tracker.contains(dim, x, y, z, SafeRestoreTracker.EntryKind.WALL)) continue;
            Block curr = world.getBlock(x, y, z);
            int meta = world.getBlockMetadata(x, y, z);
            if (curr == Blocks.air || isWater(curr)) {
                world.setBlock(x, y, z, Blocks.stonebrick, 0, 3);
                if (trackSafe) {
                    tracker.track(dim, x, y, z, SafeRestoreTracker.EntryKind.WALL, new SavedBlock(curr, meta), ElementalRules.TIMER_WALL, arenaOwned, arenaId, false, 0);
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void impactVine(WorldServer world, EntityPlayerMP player, Vec3 hit, boolean trackSafe, boolean arenaOwned, int arenaId) {
        world.playSoundEffect(hit.xCoord, hit.yCoord, hit.zCoord, "dig.grass", 1.0f, 0.8f);
        spawnParticle(world, "happyVillager", hit.xCoord, hit.yCoord + 0.2, hit.zCoord, 22, 0.9f, 0.3f, 0.9f, 0.02f);

        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(hit.xCoord - 2.8, hit.yCoord - 2.0, hit.zCoord - 2.8, hit.xCoord + 2.8, hit.yCoord + 2.5, hit.zCoord + 2.8);
        List<EntityLivingBase> mobs = world.getEntitiesWithinAABB(EntityLivingBase.class, box);
        for (EntityLivingBase mob : mobs) {
            if (mob instanceof EntityPlayer) continue;
            MobStatus ms = getMobStatus(mob.getUniqueID());
            ms.vineTicks = ElementalRules.TIMER_VINE;
            mob.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 80, 3, true));
            mob.addPotionEffect(new PotionEffect(Potion.poison.id, 80, 0, true));
        }

        int cx = MathHelper.floor_double(hit.xCoord);
        int cy = MathHelper.floor_double(hit.yCoord);
        int cz = MathHelper.floor_double(hit.zCoord);
        int dim = world.provider.dimensionId;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                if (!world.blockExists(x, cy, z)) continue;
                if (world.isAirBlock(x, cy, z) && !isPassable(world.getBlock(x, cy - 1, z)) && !isWater(world.getBlock(x, cy - 1, z))) {
                    placeVineTile(world, dim, x, cy, z, trackSafe, arenaOwned, arenaId);
                } else if (world.isAirBlock(x, cy + 1, z) && !isPassable(world.getBlock(x, cy, z)) && !isWater(world.getBlock(x, cy, z))) {
                    placeVineTile(world, dim, x, cy + 1, z, trackSafe, arenaOwned, arenaId);
                }
            }
        }
    }

    private void placeVineTile(WorldServer world, int dim, int x, int y, int z, boolean trackSafe, boolean arenaOwned, int arenaId) {
        if (tracker.contains(dim, x, y, z, SafeRestoreTracker.EntryKind.VINE)) return;
        world.setBlock(x, y, z, Blocks.carpet, 13, 3);
        tracker.track(dim, x, y, z, SafeRestoreTracker.EntryKind.VINE, new SavedBlock(Blocks.air, 0), ElementalRules.TIMER_VINE, arenaOwned, arenaId, !trackSafe, 0);
    }

    @SuppressWarnings("unchecked")
    private void impactRift(WorldServer world, EntityPlayerMP player, PlayerState st, Vec3 hit) {
        spawnParticle(world, "cloud", hit.xCoord, hit.yCoord + 0.4, hit.zCoord, 20, 1.0f, 0.5f, 1.0f, 0.08f);
        Vec3 look = player.getLookVec();
        double horizLen = Math.sqrt(look.xCoord * look.xCoord + look.zCoord * look.zCoord);
        double dx = horizLen > 1e-4 ? look.xCoord / horizLen : 1.0;
        double dz = horizLen > 1e-4 ? look.zCoord / horizLen : 0.0;

        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(hit.xCoord - 3.2, hit.yCoord - 2.0, hit.zCoord - 3.2, hit.xCoord + 3.2, hit.yCoord + 2.5, hit.zCoord + 3.2);
        List<EntityLivingBase> mobs = world.getEntitiesWithinAABB(EntityLivingBase.class, box);
        for (EntityLivingBase mob : mobs) {
            if (mob instanceof EntityPlayer) continue;
            MobStatus ms = getMobStatus(mob.getUniqueID());
            float totalDamage = ElementalRules.DMG_RIFT_HIT;
            ms.riftPushedTicks = 60;
            ms.riftStartY = mob.posY;

            // Double reaction when pushed enemy is primed with vine or fire.
            float fireBonus = st.blessing == SrConstants.BLESSING_WILDFIRE ? ElementalRules.BLESSING_WILDFIRE_BONUS : 0.0f;
            if (ElementalRules.shouldTriggerVineBurn(ms.vineTicks)) {
                ms.vineTicks = 0;
                totalDamage += ElementalRules.DMG_VINE_BURN + fireBonus;
                spawnParticle(world, "explode", mob.posX, mob.posY + 0.8, mob.posZ, 3, 0.4f, 0.4f, 0.4f, 0.02f);
                st.reactions += 1;
                sendMsg(player, "✦ 雙重反應：界躍 × 荊棘燃爆！", EnumChatFormatting.GOLD);
            } else if (ms.burnTicks > 0 || world.getBlock(MathHelper.floor_double(mob.posX), MathHelper.floor_double(mob.posY), MathHelper.floor_double(mob.posZ)) == Blocks.fire) {
                totalDamage += ElementalRules.DMG_RIFT_FIRE_BONUS + fireBonus;
                st.reactions += 1;
                sendMsg(player, "✦ 雙重反應：界躍助燃！", EnumChatFormatting.GOLD);
            }

            // Note: Frostfire Crossing arena uses a soft perimeter clamp that triggers wall-slam.
            double tx = mob.posX + dx * 1.8;
            double tz = mob.posZ + dz * 1.8;
            int bx = MathHelper.floor_double(tx);
            int by = MathHelper.floor_double(mob.posY + 0.5);
            int bz = MathHelper.floor_double(tz);
            boolean hitSolid = world.blockExists(bx, by, bz) && (!isPassable(world.getBlock(bx, by, bz)) || !isPassable(world.getBlock(bx, by + 1, bz)));
            ArenaState ownerArena = getPlayerArena(st);
            boolean hitArenaBorder = ownerArena != null && (tx < ownerArena.originX - 9.8 || tx > ownerArena.originX + 10.8 || tz < ownerArena.originZ - 9.8 || tz > ownerArena.originZ + 10.8);
            if (hitSolid || hitArenaBorder) {
                totalDamage += ElementalRules.DMG_RIFT_WALL_SLAM;
                mob.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 10, true));
                spawnParticle(world, "crit", mob.posX, mob.posY + 0.8, mob.posZ, 12, 0.5f, 0.5f, 0.5f, 0.1f);
                world.playSoundAtEntity(mob, "random.anvil_land", 0.5f, 1.3f);
                st.reactions += 1;
                sendMsg(player, "✦ 觸發反應：界躍撞牆！", EnumChatFormatting.LIGHT_PURPLE);
            } else {
                mob.addVelocity(dx * 1.15, 0.35, dz * 1.15);
                mob.velocityChanged = true;
            }
            // Apply combined damage once so hurtTime never swallows combo or wall-slam bonuses.
            mob.attackEntityFrom(DamageSource.causeIndirectMagicDamage(player, player), totalDamage);
        }
    }

    @SuppressWarnings("unchecked")
    public void tick(MinecraftServer server) {
        hudTickCounter += 1;
        for (Object obj : server.getConfigurationManager().playerEntityList) {
            EntityPlayerMP player = (EntityPlayerMP) obj;
            PlayerState st = getPlayerState(player);
            if (st.cooldown > 0) st.cooldown -= 1;

            // Soft perimeter clamp inside the 1.7.10 floating island (no Barrier block in 1.7.10).
            ArenaState playerArena = getPlayerArena(st);
            if (st.inArena && playerArena != null && player.dimension == playerArena.dimId) {
                double minX = playerArena.originX - 9.8;
                double maxX = playerArena.originX + 10.8;
                double minZ = playerArena.originZ - 9.8;
                double maxZ = playerArena.originZ + 10.8;
                if (player.posX < minX || player.posX > maxX || player.posZ < minZ || player.posZ > maxZ || player.posY < playerArena.originY - 2.0) {
                    double tx = playerArena.originX + ArenaSpec.LANDING_REL_X + 0.5;
                    double ty = playerArena.originY + ArenaSpec.LANDING_REL_Y + 1.0;
                    double tz = playerArena.originZ + ArenaSpec.LANDING_REL_Z + 0.5;
                    player.playerNetServerHandler.setPlayerLocation(tx, ty, tz, player.rotationYaw, player.rotationPitch);
                }
                if (hudTickCounter % 40 == 0) {
                    sendMsg(player, "波次 " + st.wave + "/3 | 反應 " + st.reactions + " | 擊敗 " + st.kills, EnumChatFormatting.GRAY);
                }
            }
        }

        // Tick mob elemental statuses.
        Iterator<Map.Entry<UUID, MobStatus>> mobIt = mobStatuses.entrySet().iterator();
        while (mobIt.hasNext()) {
            Map.Entry<UUID, MobStatus> entry = mobIt.next();
            EntityLivingBase found = null;
            for (WorldServer w : server.worldServers) {
                if (w == null) continue;
                Entity e = findEntityByUuid(w, entry.getKey());
                if (e instanceof EntityLivingBase) {
                    found = (EntityLivingBase) e;
                    break;
                }
            }
            if (found == null || found.isDead) {
                mobIt.remove();
                continue;
            }
            MobStatus ms = entry.getValue();
            if (ms.burnTicks > 0) {
                ms.burnTicks -= 1;
                if (ms.burnTicks == 60 || ms.burnTicks == 40 || ms.burnTicks == 20) {
                    found.attackEntityFrom(DamageSource.onFire, ElementalRules.DMG_BURN_TICK);
                }
            }
            if (ms.frostStacks >= ElementalRules.FREEZE_STACK_THRESHOLD && hudTickCounter % 10 == 0) {
                found.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 25, 127, true));
                found.addPotionEffect(new PotionEffect(Potion.digSlowdown.id, 25, 127, true));
            }
            if (ms.vineTicks > 0) ms.vineTicks -= 1;
            if (ms.riftPushedTicks > 0) {
                ms.riftPushedTicks -= 1;
                ArenaState mobArena = findArenaByMob(found.getUniqueID());
                boolean arenaFall = mobArena != null && found.dimension == mobArena.dimId && found.posY < mobArena.originY - 1.5;
                boolean openWorldFall = (ms.riftStartY - found.posY) >= 3.0;
                if (arenaFall || openWorldFall) {
                    found.attackEntityFrom(DamageSource.outOfWorld, ElementalRules.DMG_RIFT_CHASM);
                    ms.riftPushedTicks = 0;
                    if (mobArena != null && mobArena.ownerId != null) {
                        for (Object po : server.getConfigurationManager().playerEntityList) {
                            EntityPlayerMP p = (EntityPlayerMP) po;
                            if (mobArena.ownerId.equals(p.getUniqueID())) {
                                getPlayerState(p).reactions += 1;
                                sendMsg(p, "✦ 觸發反應：界躍墜淵即殺！", EnumChatFormatting.LIGHT_PURPLE);
                                break;
                            }
                        }
                    }
                }
            }
            if (ms.burnTicks <= 0 && ms.vineTicks <= 0 && ms.frostStacks <= 0 && ms.riftPushedTicks <= 0) {
                mobIt.remove();
            }
        }

        // Tick temporary tile auras (fire burn refresh, vine snare refresh, steam cloud slowness).
        if (hudTickCounter % 5 == 0) {
            for (SafeRestoreTracker.Entry<SavedBlock> entry : tracker.getActiveEntries()) {
                WorldServer world = server.worldServerForDimension(entry.pos.dimId);
                if (world == null || !world.blockExists(entry.pos.x, entry.pos.y, entry.pos.z)) continue;
                double cx = entry.pos.x + 0.5;
                double cy = entry.pos.y + 0.5;
                double cz = entry.pos.z + 0.5;
                if (entry.kind == SafeRestoreTracker.EntryKind.STEAM) {
                    if (hudTickCounter % 10 == 0) {
                        spawnParticle(world, "cloud", cx, cy, cz, 2, 0.4f, 0.35f, 0.4f, 0.01f);
                    }
                    AxisAlignedBB box = AxisAlignedBB.getBoundingBox(cx - 1.5, cy - 1.0, cz - 1.5, cx + 1.5, cy + 1.5, cz + 1.5);
                    for (Object obj : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                        EntityLivingBase mob = (EntityLivingBase) obj;
                        if (!(mob instanceof EntityPlayer)) {
                            mob.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 20, 0, true));
                        }
                    }
                } else if (entry.kind == SafeRestoreTracker.EntryKind.FIRE) {
                    AxisAlignedBB box = AxisAlignedBB.getBoundingBox(cx - 1.1, cy - 0.8, cz - 1.1, cx + 1.1, cy + 1.2, cz + 1.1);
                    for (Object obj : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                        EntityLivingBase mob = (EntityLivingBase) obj;
                        if (!(mob instanceof EntityPlayer)) {
                            MobStatus ms = getMobStatus(mob.getUniqueID());
                            if (ms.burnTicks <= 20) ms.burnTicks = 40;
                        }
                    }
                } else if (entry.kind == SafeRestoreTracker.EntryKind.VINE) {
                    AxisAlignedBB box = AxisAlignedBB.getBoundingBox(cx - 1.1, cy - 0.8, cz - 1.1, cx + 1.1, cy + 1.2, cz + 1.1);
                    for (Object obj : world.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                        EntityLivingBase mob = (EntityLivingBase) obj;
                        if (!(mob instanceof EntityPlayer)) {
                            mob.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 2, true));
                            MobStatus ms = getMobStatus(mob.getUniqueID());
                            if (ms.vineTicks < 60) ms.vineTicks = 80;
                        }
                    }
                }
            }
        }

        // Tick terrain restoration and wildfire spread.
        tracker.tick(new SafeRestoreTracker.RestoreCallback<SavedBlock>() {
            @Override
            public void onSpreadFire(SafeRestoreTracker.Entry<SavedBlock> entry) {
                WorldServer world = server.worldServerForDimension(entry.pos.dimId);
                if (world == null) return;
                for (ElementalRules.BlockCoord n : ElementalRules.getAdjacentSpreadNeighbors(entry.pos.x, entry.pos.y, entry.pos.z, entry.fireRing + 1)) {
                    if (world.blockExists(n.x, n.y, n.z) && isFlammable(world.getBlock(n.x, n.y, n.z))) {
                        igniteAt(world, n.x, n.y, n.z, !entry.persistOpen, entry.arenaOwned, entry.arenaId, n.ring);
                    }
                }
            }

            @Override
            public void onExpire(SafeRestoreTracker.Entry<SavedBlock> entry) {
                restoreEntry(server, entry);
            }
        });

        // Tick each active arena independently (wave progression and victory auto-return).
        List<ArenaState> snapshot = new java.util.ArrayList<ArenaState>(arenas.values());
        for (ArenaState a : snapshot) {
            if (!arenas.containsKey(a.arenaId)) continue;
            EntityPlayerMP owner = null;
            for (Object obj : server.getConfigurationManager().playerEntityList) {
                EntityPlayerMP p = (EntityPlayerMP) obj;
                if (a.ownerId.equals(p.getUniqueID())) {
                    owner = p;
                    break;
                }
            }
            if (owner == null) continue;
            PlayerState st = getPlayerState(owner);
            WorldServer arenaWorld = server.worldServerForDimension(a.dimId);
            if (arenaWorld == null) continue;

            if (st.inArena && st.arenaId == a.arenaId && st.wave >= 1 && st.wave <= 3) {
                int alive = 0;
                for (UUID mobId : a.mobIds) {
                    Entity m = findEntityByUuid(arenaWorld, mobId);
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
                        arenaWorld.playSoundAtEntity(owner, "random.levelup", 0.9f, 1.1f);
                        sendMsg(owner, "★ 制霸浮島戰場！5 秒後自動清除並返回原位。", EnumChatFormatting.GOLD);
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

    private void spawnParticle(WorldServer world, String name, double x, double y, double z, int count, float dx, float dy, float dz, float speed) {
        S2APacketParticles pkt = new S2APacketParticles(name, (float) x, (float) y, (float) z, dx, dy, dz, speed, count);
        for (Object obj : world.playerEntities) {
            if (obj instanceof EntityPlayerMP) {
                EntityPlayerMP p = (EntityPlayerMP) obj;
                if (p.getDistanceSq(x, y, z) <= 64.0 * 64.0) {
                    p.playerNetServerHandler.sendPacket(pkt);
                }
            }
        }
    }

    private void restoreEntry(MinecraftServer server, SafeRestoreTracker.Entry<SavedBlock> entry) {
        WorldServer world = server.worldServerForDimension(entry.pos.dimId);
        if (world == null) return;
        int x = entry.pos.x;
        int y = entry.pos.y;
        int z = entry.pos.z;
        if (!world.blockExists(x, y, z)) return;
        Block curr = world.getBlock(x, y, z);

        if (entry.kind == SafeRestoreTracker.EntryKind.WALL && curr == Blocks.stonebrick) {
            SavedBlock orig = entry.originalState != null ? entry.originalState : new SavedBlock(Blocks.air, 0);
            world.setBlock(x, y, z, orig.block, orig.meta, 3);
        } else if (entry.kind == SafeRestoreTracker.EntryKind.ICE_TEMP && (curr == Blocks.packed_ice || curr == Blocks.ice)) {
            world.setBlock(x, y, z, Blocks.water, 0, 3);
        } else if (entry.kind == SafeRestoreTracker.EntryKind.STEAM && !entry.persistOpen && curr == Blocks.air) {
            world.setBlock(x, y, z, Blocks.water, 0, 3);
        } else if (entry.kind == SafeRestoreTracker.EntryKind.VINE && !entry.persistOpen && curr == Blocks.carpet) {
            world.setBlock(x, y, z, Blocks.air, 0, 3);
        } else if (entry.kind == SafeRestoreTracker.EntryKind.FIRE && !entry.persistOpen) {
            if (curr == Blocks.fire || curr == Blocks.air) {
                SavedBlock orig = entry.originalState != null ? entry.originalState : new SavedBlock(Blocks.air, 0);
                world.setBlock(x, y, z, orig.block, orig.meta, 3);
            }
        } else if (entry.kind == SafeRestoreTracker.EntryKind.MELT_NATIVE) {
            if (isWater(curr) || curr == Blocks.air) {
                world.setBlock(x, y, z, entry.originalState.block, entry.originalState.meta, 3);
            }
        }
    }

    private boolean isWater(Block b) {
        return b == Blocks.water || b == Blocks.flowing_water;
    }

    private boolean isPassable(Block b) {
        return b == Blocks.air || b == Blocks.tallgrass || b == Blocks.double_plant ||
            b == Blocks.red_flower || b == Blocks.yellow_flower || b == Blocks.snow_layer ||
            b == Blocks.carpet || b == Blocks.vine || b.getMaterial() == Material.air;
    }

    private boolean isFlammable(Block b) {
        return b == Blocks.tallgrass || b == Blocks.double_plant || b == Blocks.leaves ||
            b == Blocks.leaves2 || b == Blocks.wool || b == Blocks.carpet ||
            b == Blocks.vine || b == Blocks.red_flower || b == Blocks.yellow_flower;
    }

    private boolean isMeltable(Block b) {
        return b == Blocks.ice || b == Blocks.packed_ice || b == Blocks.snow_layer || b == Blocks.snow;
    }

    private void sendMsg(EntityPlayerMP player, String text, EnumChatFormatting color) {
        ChatComponentText msg = new ChatComponentText(text);
        msg.getChatStyle().setColor(color);
        player.addChatMessage(msg);
    }
}

package com.hoshivel.srmc.forge112;

import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Dev-only headless verification harness active ONLY when -Dsrmc.autoCaptureDir is set.
 * Creates an isolated creative flat world, places the Astral Sandbox Table on a plinth,
 * equips all 3 items in hotbar, captures 06-inworld-1.12.2.png and 01-title-1.12.2.png, and exits cleanly.
 */
@SideOnly(Side.CLIENT)
public class AutoCapture1122 {
    private static final String PROP = "srmc.autoCaptureDir";

    private final Path outDir;
    private boolean worldTriggered = false;
    private boolean worldPrepared = false;
    private int waitTicks = 0;
    private int step = 0;
    private String pendingCaptureName = null;
    private AstralSandboxScreen activeScreen = null;

    public static AutoCapture1122 createIfEnabled() {
        String raw = System.getProperty(PROP);
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        return new AutoCapture1122(Paths.get(raw.trim()));
    }

    private AutoCapture1122(Path outDir) {
        this.outDir = outDir;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        final Minecraft mc = Minecraft.getMinecraft();
        mc.gameSettings.pauseOnLostFocus = false;

        if (mc.player == null && mc.currentScreen instanceof GuiMainMenu && !worldTriggered) {
            worldTriggered = true;
            try {
                Files.createDirectories(outDir);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            String folderName = "sr_mc_capture_" + System.currentTimeMillis();
            WorldSettings settings = new WorldSettings(12345L, GameType.CREATIVE, false, false, WorldType.FLAT);
            mc.launchIntegratedServer(folderName, "SR Astral Showcase", settings);
            return;
        }

        if (mc.player == null || mc.world == null) {
            return;
        }

        if (!worldPrepared) {
            final MinecraftServer server = mc.getIntegratedServer();
            if (server != null) {
                worldPrepared = true;
                server.addScheduledTask(new Runnable() {
                    @Override
                    public void run() {
                        prepareScene(server);
                    }
                });
                waitTicks = 60;
            }
            return;
        }

        if (pendingCaptureName != null) {
            return;
        }

        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        switch (step) {
            case 0:
                pendingCaptureName = "06-inworld-1.12.2.png";
                step++;
                waitTicks = 20;
                break;
            case 1:
                activeScreen = new AstralSandboxScreen(false, BlockPos.ORIGIN, new AstralWorldState());
                mc.displayGuiScreen(activeScreen);
                activeScreen.app.setScreenMode(0);
                activeScreen.app.onMouseMove(110, 226);
                step++;
                waitTicks = 20;
                break;
            case 2:
                pendingCaptureName = "01-title-1.12.2.png";
                step++;
                waitTicks = 20;
                break;
            default:
                System.out.println("[sr-mc] AutoCapture1122 complete -> " + outDir.toAbsolutePath());
                mc.shutdown();
                break;
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || pendingCaptureName == null) {
            return;
        }
        String fileName = pendingCaptureName;
        pendingCaptureName = null;
        Minecraft mc = Minecraft.getMinecraft();
        try {
            Files.createDirectories(outDir);
            ScreenShotHelper.saveScreenshot(outDir.toFile(), fileName, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
            Path saved = outDir.resolve("screenshots").resolve(fileName);
            Path target = outDir.resolve(fileName);
            if (Files.exists(saved)) {
                Files.move(saved, target, StandardCopyOption.REPLACE_EXISTING);
                try {
                    Files.deleteIfExists(outDir.resolve("screenshots"));
                } catch (Exception ignored) {
                }
                System.out.println("[sr-mc] Saved screenshot: " + target.toAbsolutePath() + " (" + mc.displayWidth + "x" + mc.displayHeight + ")");
            } else {
                System.err.println("[sr-mc] Screenshot file not found at: " + saved.toAbsolutePath());
            }
        } catch (Exception ex) {
            System.err.println("[sr-mc] Failed to save screenshot " + fileName + ": " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private static void prepareScene(MinecraftServer server) {
        if (server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        WorldServer world = server.getWorld(0);
        EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);
        BlockPos base = player.getPosition();
        BlockPos tablePos = base.add(0, 0, -3);

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean cross = (dx == 0 || dz == 0);
                world.setBlockState(
                        tablePos.add(dx, -1, dz),
                        cross ? Blocks.STONEBRICK.getStateFromMeta(3) : Blocks.OBSIDIAN.getDefaultState(),
                        3
                );
                world.setBlockState(tablePos.add(dx, 0, dz), Blocks.AIR.getDefaultState(), 3);
                world.setBlockState(tablePos.add(dx, 1, dz), Blocks.AIR.getDefaultState(), 3);
                world.setBlockState(tablePos.add(dx, 2, dz), Blocks.AIR.getDefaultState(), 3);
            }
        }
        world.setBlockState(tablePos, SrMcMod.ASTRAL_TABLE_BLOCK.getDefaultState(), 3);
        net.minecraft.tileentity.TileEntity te = world.getTileEntity(tablePos);
        if (te instanceof AstralTableTileEntity) {
            AstralWorldState showcase = new AstralWorldState();
            showcase.applyPreset(0);
            showcase.setStructure(4, 3, AstralWorldState.STRUCTURE_BRIDGE);
            showcase.setStructure(2, 2, AstralWorldState.STRUCTURE_SHRINE);
            showcase.setStructure(5, 4, AstralWorldState.STRUCTURE_CAMPFIRE);
            showcase.setStructure(1, 5, AstralWorldState.STRUCTURE_TOWER);
            showcase.setStructure(6, 2, AstralWorldState.STRUCTURE_PORTAL);
            showcase.setClearedNodes(6);
            showcase.setBlessingId(6);
            ((AstralTableTileEntity) te).setWorldState(showcase);
        }
        world.setWorldTime(6000L);

        player.inventory.setInventorySlotContents(0, new ItemStack(SrMcMod.ASTRAL_TABLE_ITEM));
        player.inventory.setInventorySlotContents(1, new ItemStack(SrMcMod.ASTRAL_ASTROLABE_ITEM));
        player.inventory.setInventorySlotContents(2, new ItemStack(SrMcMod.ELEMENTAL_WAND_ITEM));
        player.inventoryContainer.detectAndSendChanges();

        double px = tablePos.getX() + 2.65;
        double py = tablePos.getY() + 1.85;
        double pz = tablePos.getZ() + 2.65;
        player.connection.setPlayerLocation(px, py, pz, 135.0f, 18.5f);
    }
}

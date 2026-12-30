package com.hoshivel.srmc.fabric26;

import com.hoshivel.srmc.core.AstralGodSandbox;
import com.hoshivel.srmc.core.AstralWorldState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Dev-only headless verification harness active ONLY when -Dsrmc.autoCaptureDir is set.
 * Creates an isolated creative world, places the Astral Sandbox Table with its 3D hologram,
 * captures 6 real 1280x720 OpenGL screenshots, and exits cleanly.
 */
final class AutoCaptureController {
    private static final String PROP = "srmc.autoCaptureDir";
    private final Path outDir;
    private int step = 0;
    private int waitTicks = 0;
    private boolean worldTriggered = false;
    private boolean worldPrepared = false;
    private final AtomicInteger pendingSaves = new AtomicInteger(0);
    private AstralSandboxScreen activeScreen = null;

    static AutoCaptureController createIfEnabled() {
        String raw = System.getProperty(PROP);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return new AutoCaptureController(Path.of(raw.trim()));
    }

    private AutoCaptureController(Path outDir) {
        this.outDir = outDir;
    }

    void tick(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        if (mc.player == null && (mc.gui.screen() instanceof TitleScreen
                || mc.gui.screen() instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen) && !worldTriggered) {
            worldTriggered = true;
            try {
                Files.createDirectories(outDir);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            String folderName = "sr_mc_capture_" + System.currentTimeMillis();
            LevelSettings settings = new LevelSettings(
                    "SR Astral Showcase",
                    GameType.CREATIVE,
                    new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false),
                    true,
                    WorldDataConfiguration.DEFAULT
            );
            WorldOptions options = new WorldOptions(12345L, false, false);
            mc.createWorldOpenFlows().createFreshLevel(
                    folderName, settings, options, WorldPresets::createTestWorldDimensions, mc.gui.screen()
            );
            return;
        }

        if (mc.player == null || mc.level == null) {
            return;
        }

        if (!worldPrepared) {
            worldPrepared = true;
            MinecraftServer server = mc.getSingleplayerServer();
            if (server != null) {
                server.execute(() -> prepareScene(server));
            }
            waitTicks = 60;
            return;
        }

        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        switch (step) {
            case 0:
                // 06: Live placed Astral Sandbox Table + 3D hologram + hotbar items
                capture(mc, "06-inworld-3d-table.png");
                step++;
                waitTicks = 20;
                break;
            case 1:
                activeScreen = new AstralSandboxScreen(false, BlockPos.ZERO, new AstralWorldState());
                mc.gui.setScreen(activeScreen);
                activeScreen.app.setScreenMode(0);
                activeScreen.app.onMouseMove(110, 226);
                step++;
                waitTicks = 15;
                break;
            case 2:
                capture(mc, "01-title.png");
                activeScreen.app.setScreenMode(1);
                activeScreen.app.expedition.showingMap = false;
                activeScreen.app.onMouseMove(274, 108);
                step++;
                waitTicks = 15;
                break;
            case 3:
                capture(mc, "02-expedition.png");
                activeScreen.app.openConstellationMap();
                activeScreen.app.onMouseMove(198, 104);
                step++;
                waitTicks = 15;
                break;
            case 4:
                capture(mc, "03-constellation.png");
                activeScreen.app.setScreenMode(2);
                activeScreen.app.sandbox.activeBrush = AstralGodSandbox.Brush.FIRE;
                activeScreen.app.sandbox.stepSimulation();
                activeScreen.app.sandbox.stepSimulation();
                activeScreen.app.onMouseMove(250, 112);
                step++;
                waitTicks = 15;
                break;
            case 5:
                capture(mc, "04-god-sandbox.png");
                activeScreen.app.setScreenMode(3);
                activeScreen.app.timeSeconds = 2.6f;
                activeScreen.app.theater.selectReaction(1);
                activeScreen.app.onMouseMove(340, 70);
                step++;
                waitTicks = 15;
                break;
            case 6:
                capture(mc, "05-reaction-portal.png");
                step++;
                waitTicks = 25;
                break;
            default:
                if (pendingSaves.get() == 0) {
                    System.out.println("[sr-mc] AutoCapture complete -> " + outDir.toAbsolutePath());
                    mc.stop();
                }
                break;
        }
    }

    private void prepareScene(MinecraftServer server) {
        ServerLevel level = server.overworld();
        if (server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        BlockPos base = player.blockPosition();
        BlockPos tablePos = base.offset(0, 0, -3);

        // Neat obsidian & gold plinth around the placed Astral Sandbox Table
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(tablePos.offset(dx, -1, dz), (dx == 0 || dz == 0) ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState(), 3);
                level.setBlock(tablePos.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(tablePos.offset(dx, 1, dz), Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(tablePos.offset(dx, 2, dz), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        level.setBlock(tablePos, SrMcMod.ASTRAL_TABLE_BLOCK.defaultBlockState(), 3);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "time set noon");

        // Equip all 3 bespoke items in hotbar slots 0..2
        player.getInventory().setItem(0, new ItemStack(SrMcMod.ASTRAL_TABLE_ITEM));
        player.getInventory().setItem(1, new ItemStack(SrMcMod.ASTRAL_ASTROLABE_ITEM));
        player.getInventory().setItem(2, new ItemStack(SrMcMod.ELEMENTAL_WAND_ITEM));

        // Frame table + floating 3D hologram cleanly from slightly above
        double px = tablePos.getX() + 2.65;
        double py = tablePos.getY() + 1.85;
        double pz = tablePos.getZ() + 2.65;
        player.teleportTo(level, px, py, pz, java.util.Set.of(), 135.0f, 20.0f, true);
    }

    private void capture(Minecraft mc, String fileName) {
        Path dest = outDir.resolve(fileName);
        pendingSaves.incrementAndGet();
        Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), img -> {
            try (img) {
                img.writeToFile(dest);
                System.out.println("[sr-mc] Saved screenshot: " + dest.toAbsolutePath() + " (" + img.getWidth() + "x" + img.getHeight() + ")");
            } catch (Exception ex) {
                System.err.println("[sr-mc] Failed to save screenshot " + fileName + ": " + ex.getMessage());
            } finally {
                pendingSaves.decrementAndGet();
            }
        });
    }
}

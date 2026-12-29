package dev.crazycraft.heartharvest.test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** With -Dheart_harvest.clientTest=true: earns, loses and regains hearts in a real world, and photographs the health bar at every step. */
@EventBusSubscriber(modid = HarvestTests.MOD_ID, value = Dist.CLIENT)
public final class HeartBarTest {
    private static final String WORLD = "hearts-" + System.currentTimeMillis();
    private static final int STEP = 30;
    private static boolean started, reopened;
    private static int ticks, age;
    private static volatile Throwable failure;

    private HeartBarTest() {}

    @SubscribeEvent static void tick(ClientTickEvent.Pre event) {
        if (!Boolean.getBoolean("heart_harvest.clientTest")) return;
        if (failure != null) throw new IllegalStateException("The server side of the test failed", failure);
        var client = Minecraft.getInstance();
        if (!client.isGameLoadFinished()) return;
        if (++age > 6000) throw new IllegalStateException("Stuck at step " + ticks / STEP + " on the screen " + client.gui.screen());
        if (!started) {
            started = true;
            client.options.pauseOnLostFocus = false;
            client.options.renderDistance().set(4);
            client.options.guiScale().set(3);
            client.getWindow().setWindowed(1280, 720);
            client.createWorldOpenFlows().createFreshLevel(WORLD,
                    new LevelSettings("Hearts", GameType.SURVIVAL, LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
                    new WorldOptions(26, false, false), registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
                            .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
            return;
        }
        if (reopened && client.level == null && client.getSingleplayerServer() == null && ticks == 0) {
            ticks = 1000;
            client.createWorldOpenFlows().openWorld(WORLD, () -> failure = new IllegalStateException("Could not reopen the world"));
            return;
        }
        if (client.player == null || client.level == null || client.getSingleplayerServer() == null || client.gui.screen() != null) return;
        if (++ticks % STEP != 0) return;
        switch (ticks / STEP) {
            case 1 -> {
                pictures(client);
                colours(client);
                server(client, player -> {
                    run(player, "time set noon");
                    run(player, "gamerule minecraft:spawn_mobs false");
                    run(player, "gamerule minecraft:natural_health_regeneration false");
                    run(player, "tp @p 0.5 -60 0.5 0 20");
                });
            }
            case 2 -> shows(client, "1-ten-hearts", 20, 20);
            case 3 -> server(client, player -> { for (int i = 0; i < 10; i++) HarvestTests.slay(player, EntityTypes.ZOMBIE, 0); });
            case 4 -> shows(client, "2-ten-zombies-later", 21, 21);
            // 6 bosses and 1,000 health more make 50 health altogether.
            case 5 -> server(client, player -> {
                for (int i = 0; i < 6; i++) HarvestTests.slay(player, EntityTypes.COW, 800);
                HarvestTests.slay(player, EntityTypes.COW, 600);
                HarvestTests.slay(player, EntityTypes.COW, 400);
            });
            case 6 -> shows(client, "3-row-three", 50, 50);
            case 7 -> server(client, player -> player.setHealth(43));
            case 8 -> shows(client, "4-half-hearts-left-in-row-three", 43, 50);
            // Ten hearts of damage.
            case 9 -> server(client, player -> player.setHealth(30));
            case 10 -> shows(client, "5-ten-hearts-of-damage", 30, 50);
            case 11 -> server(client, player -> player.setHealth(13));
            case 12 -> shows(client, "6-row-one", 13, 50);
            case 13 -> server(client, player -> player.heal(20));
            case 14 -> shows(client, "7-healed-back-to-row-two", 33, 50);
            case 15 -> server(client, player -> {
                run(player, "effect give @p minecraft:absorption 60 1");
                run(player, "item replace entity @p armor.chest with minecraft:iron_chestplate");
            });
            case 16 -> shows(client, "8-absorption-and-armour", 33, 50);
            case 17 -> server(client, player -> {
                run(player, "effect clear @p");
                run(player, "effect give @p minecraft:wither 60 0");
                player.setHealth(47);
            });
            case 18 -> photo(client, "9-wither");
            case 19 -> server(client, player -> {
                run(player, "effect clear @p");
                run(player, "effect give @p minecraft:poison 60 0");
                player.setHealth(47);
            });
            case 20 -> photo(client, "10-poison");
            case 21 -> server(client, player -> {
                run(player, "effect clear @p");
                player.setTicksFrozen(1000);
                player.setHealth(47);
            });
            case 22 -> photo(client, "11-frozen");
            case 23 -> server(client, player -> {
                player.setTicksFrozen(0);
                player.setHealth(45);
            });
            case 24 -> {
                shows(client, null, 45, 50);
                ticks = 0;
                reopened = true;
                client.disconnectWithSavingScreen();
            }
            case 35 -> shows(client, "12-after-reopening-the-world", 45, 50);
            // One of each colour, and the first of them again.
            case 36 -> server(client, player -> { for (int i = 0; i < 38; i++) HarvestTests.slay(player, EntityTypes.COW, 800); });
            case 37, 39, 41, 43, 45, 47, 49 -> {
                int row = 4 + (ticks / STEP - 37) / 2;
                server(client, player -> player.setHealth(row * 20 - 7));
            }
            case 38, 40, 42, 44, 46, 48, 50 -> {
                int row = 4 + (ticks / STEP - 38) / 2;
                shows(client, "row-" + row, row * 20 - 7, 202);
            }
            case 52 -> {
                try {
                    Files.writeString(client.gameDirectory.toPath().resolve("passed.txt"), WORLD);
                } catch (IOException problem) {
                    throw new UncheckedIOException(problem);
                }
                client.stop();
            }
            default -> { }
        }
    }

    /** The client itself must know this health, or the bar would show something else. */
    private static void shows(Minecraft client, String picture, float health, float most) {
        System.out.println("Heart bar test: " + picture + " with " + client.player.getHealth() + " of " + client.player.getMaxHealth() + " health");
        if (client.player.getHealth() != health || client.player.getMaxHealth() != most)
            throw new IllegalStateException("The client must show " + health + " of " + most + " health for " + picture);
        if (picture != null) photo(client, picture);
    }

    /** Every heart that the bar can ask for, also those of hardcore worlds and illnesses that this test never sees. */
    private static void pictures(Minecraft client) {
        for (var hardcore : new String[]{"", "hardcore_"}) {
            var slot = "hud/heart/container" + (hardcore.isEmpty() ? "" : "_hardcore");
            exists(client, Identifier.withDefaultNamespace(slot));
            exists(client, Identifier.withDefaultNamespace(slot + "_blinking"));
            for (var size : new String[]{"full", "half"}) {
                for (var kind : new String[]{"", "poisoned_", "withered_", "frozen_", "absorbing_"})
                    exists(client, Identifier.withDefaultNamespace("hud/heart/" + kind + hardcore + size));
                for (int colour = 1; colour <= 8; colour++)
                    exists(client, Identifier.fromNamespaceAndPath("heart_harvest", "hud/heart/" + hardcore + size + "_" + colour));
            }
        }
    }

    /** A row must not look like an illness. Two colours are easy to tell apart from a distance of about 40 on. */
    private static void colours(Minecraft client) {
        for (var illness : new String[]{"withered", "poisoned", "frozen", "absorbing"}) {
            int its = colour(client, Identifier.withDefaultNamespace("hud/heart/" + illness + "_full"));
            for (int row = 1; row <= 9; row++) {
                int mine = colour(client, row == 1 ? Identifier.withDefaultNamespace("hud/heart/full") : Identifier.fromNamespaceAndPath("heart_harvest", "hud/heart/full_" + (row - 1)));
                double[] one = lab(its), other = lab(mine);
                double distance = Math.sqrt(Math.pow(one[0] - other[0], 2) + Math.pow(one[1] - other[1], 2) + Math.pow(one[2] - other[2], 2));
                System.out.printf("Heart colours: row %d %06X is %.0f from %s %06X%n", row, mine & 0xFFFFFF, distance, illness, its & 0xFFFFFF);
                if (distance < 40 && (illness.equals("withered") || illness.equals("poisoned")))
                    throw new IllegalStateException("Row " + row + " looks " + illness);
            }
        }
    }

    /** The colour that covers most of the heart. */
    private static int colour(Minecraft client, Identifier heart) {
        var image = client.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(heart).contents().getOriginalImage();
        var count = new HashMap<Integer, Integer>();
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++) if (image.getPixel(x, y) >>> 24 == 255) count.merge(image.getPixel(x, y), 1, Integer::sum);
        return Collections.max(count.entrySet(), Map.Entry.comparingByValue()).getKey();
    }

    /** CIELAB, in which distances are close to how different colours look. */
    private static double[] lab(int colour) {
        var light = new double[3];
        for (int i = 0; i < 3; i++) {
            double part = (colour >> 16 - 8 * i & 255) / 255.0;
            light[i] = part > 0.04045 ? Math.pow((part + 0.055) / 1.055, 2.4) : part / 12.92;
        }
        double x = curve((0.4124 * light[0] + 0.3576 * light[1] + 0.1805 * light[2]) / 0.9505);
        double y = curve(0.2126 * light[0] + 0.7152 * light[1] + 0.0722 * light[2]);
        double z = curve((0.0193 * light[0] + 0.1192 * light[1] + 0.9505 * light[2]) / 1.089);
        return new double[]{116 * y - 16, 500 * (x - y), 200 * (y - z)};
    }

    private static double curve(double part) { return part > 0.008856 ? Math.cbrt(part) : 7.787 * part + 16 / 116.0; }

    private static void exists(Minecraft client, Identifier heart) {
        var sprite = client.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(heart);
        if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) throw new IllegalStateException("There is no picture " + heart);
    }

    private static void photo(Minecraft client, String name) {
        Screenshot.grab(client.gameDirectory, name + ".png", client.gameRenderer.mainRenderTarget(), 1, message -> {});
    }

    private static void server(Minecraft client, Consumer<ServerPlayer> task) {
        var server = client.getSingleplayerServer();
        server.execute(() -> {
            try {
                task.accept(server.getPlayerList().getPlayers().getFirst());
            } catch (RuntimeException problem) {
                failure = problem;
            }
        });
    }

    private static void run(ServerPlayer player, String command) {
        var server = player.level().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }
}

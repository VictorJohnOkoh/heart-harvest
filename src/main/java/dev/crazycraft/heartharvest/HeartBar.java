package dev.crazycraft.heartharvest;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Takes the place of Minecraft's health bar, which would pile up a new line for every ten hearts. This one always shows the row that the
 * player is on, in the colour of that row, over the colour of the row beneath. The number to its left says which row it is.
 */
@EventBusSubscriber(modid = HeartHarvest.MOD_ID, value = Dist.CLIENT)
final class HeartBar {
    private static final int HEARTS = Hearts.ROW / 2, STEP = 8, SIZE = 9, LINE = 10;

    private HeartBar() {}

    @SubscribeEvent static void register(RegisterGuiLayersEvent event) {
        event.replaceLayer(VanillaGuiLayers.PLAYER_HEALTH, (graphics, time) -> draw(graphics));
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        var game = Minecraft.getInstance();
        var hud = game.gui.hud;
        if (hud.isHidden() || game.gameMode == null || !game.gameMode.canHurtPlayer() || !(game.getCameraEntity() instanceof Player player)) return;
        int health = Mth.ceil(player.getHealth()), gold = Mth.ceil(player.getAbsorptionAmount());
        int row = Hearts.row(health), left = Hearts.inRow(health);
        // Below the first row every slot is taken by the row beneath, so only the first one can be shorter than ten hearts.
        int slots = row > 1 ? HEARTS : Math.min(HEARTS, Mth.ceil(player.getMaxHealth() / 2));
        int x = graphics.guiWidth() / 2 - 91, y = graphics.guiHeight() - hud.leftHeight;
        int goldLines = Mth.positiveCeilDiv(gold, Hearts.ROW);
        // The armour bar goes on top of whatever is left of the hotbar.
        hud.leftHeight += LINE * (1 + goldLines);

        boolean hardcore = player.level().getLevelData().isHardcore();
        var slot = vanilla("container" + (hardcore ? "_hardcore" : "") + (player.hurtTime / 3 % 2 == 1 ? "_blinking" : ""));
        // An illness shows on the row that it eats into.
        var illness = player.hasEffect(MobEffects.POISON) ? "poisoned_" : player.hasEffect(MobEffects.WITHER) ? "withered_"
                : player.isFullyFrozen() ? "frozen_" : null;
        var shaking = health + gold <= 4 ? new Random(player.tickCount * 312871L) : null;
        int bouncing = player.hasEffect(MobEffects.REGENERATION) ? player.tickCount % 25 : -1;

        for (int heart = 0; heart < slots; heart++) {
            int at = x + heart * STEP, top = y + (shaking == null ? 0 : shaking.nextInt(2)) - (heart == bouncing ? 2 : 0);
            sprite(graphics, slot, at, top);
            // Only where it can be seen: some of Minecraft's hearts are a pixel smaller than others.
            if (row > 1 && left < heart * 2 + 2) heart(graphics, row - 1, null, false, hardcore, at, top);
            if (left > heart * 2) heart(graphics, row, illness, left == heart * 2 + 1, hardcore, at, top);
        }
        for (int heart = 0; heart * 2 < gold; heart++) {
            int at = x + heart % HEARTS * STEP, top = y - LINE * (1 + heart / HEARTS);
            sprite(graphics, vanilla("container" + (hardcore ? "_hardcore" : "")), at, top);
            sprite(graphics, vanilla("absorbing_" + (hardcore ? "hardcore_" : "") + (gold == heart * 2 + 1 ? "half" : "full")), at, top);
        }
        var number = String.valueOf(row);
        graphics.text(game.font, number, x - 3 - game.font.width(number), y + 1, ColouredHearts.colour(row), true);
    }

    /** An illness has its own hearts, whatever the row. */
    private static void heart(GuiGraphicsExtractor graphics, int row, String illness, boolean half, boolean hardcore, int x, int y) {
        var name = (hardcore ? "hardcore_" : "") + (half ? "half" : "full");
        sprite(graphics, illness == null ? ColouredHearts.sprite(row, name) : vanilla(illness + name), x, y);
    }

    private static void sprite(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, SIZE, SIZE);
    }

    private static Identifier vanilla(String name) { return Identifier.withDefaultNamespace("hud/heart/" + name); }
}

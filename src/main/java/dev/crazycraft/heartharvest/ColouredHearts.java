package dev.crazycraft.heartharvest;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterSpriteSourcesEvent;

/**
 * Minecraft's own red heart in the colours of the higher rows. The pictures are made while the game loads, from the heart in the player's
 * resource packs, so nothing but the colour changes. assets/minecraft/atlases/gui.json asks for them.
 */
@EventBusSubscriber(modid = HeartHarvest.MOD_ID, value = Dist.CLIENT)
final class ColouredHearts implements SpriteSource {
    /**
     * Red, orange, green, turquoise, blue, purple, pink, white and grey, from the first row up and then over again. The first is Minecraft's
     * red. Black, yellow-green and gold must stay out, because wither, poison and absorption have them.
     */
    private static final int[] COLOURS = {0xFFFF1313, 0xFFFF8C1A, 0xFF2ECC40, 0xFF25D9D0, 0xFF3D7DFF, 0xFF9A4DFF, 0xFFFF6AD5, 0xFFEEEEEE, 0xFF8E8E8E};
    private static final MapCodec<ColouredHearts> CODEC = MapCodec.unit(new ColouredHearts());

    private ColouredHearts() {}

    @SubscribeEvent static void register(RegisterSpriteSourcesEvent event) {
        event.register(Identifier.fromNamespaceAndPath(HeartHarvest.MOD_ID, "coloured_hearts"), CODEC);
    }

    static int colour(int row) { return COLOURS[index(row)]; }

    /** The picture for a heart in this row, where the name is that of Minecraft's red one, such as hardcore_half. */
    static Identifier sprite(int row, String name) {
        var red = Identifier.withDefaultNamespace("hud/heart/" + name);
        return index(row) == 0 ? red : coloured(red, index(row));
    }

    private static int index(int row) { return (row - 1) % COLOURS.length; }

    private static Identifier coloured(Identifier red, int index) {
        return Identifier.fromNamespaceAndPath(HeartHarvest.MOD_ID, red.getPath() + "_" + index);
    }

    @Override public void run(ResourceManager resources, Output output) {
        for (var name : List.of("full", "half", "hardcore_full", "hardcore_half")) {
            var red = sprite(1, name);
            var file = resources.getResource(red.withPath(path -> "textures/gui/sprites/" + path + ".png"));
            if (file.isEmpty()) continue;
            for (int index = 1; index < COLOURS.length; index++) {
                int colour = COLOURS[index];
                var id = coloured(red, index);
                output.add(id, loader -> loader.loadSprite(id, file.get(), (sprite, size, image, animation, more, texture) -> {
                    for (int y = 0; y < image.getHeight(); y++)
                        for (int x = 0; x < image.getWidth(); x++) image.setPixel(x, y, recolour(image.getPixel(x, y), colour));
                    return new SpriteContents(sprite, size, image, animation, more, texture);
                }));
            }
        }
    }

    /** Keeps how bright and how pale the pixel is, so highlights stay white and shadows stay dark, and swaps only its hue. */
    static int recolour(int pixel, int colour) {
        int red = pixel >> 16 & 255, green = pixel >> 8 & 255, blue = pixel & 255;
        int bright = Math.max(red, Math.max(green, blue)), pale = Math.min(red, Math.min(green, blue));
        int made = pixel & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) made |= pale + (bright - pale) * (colour >> shift & 255) / 255 << shift;
        return made;
    }

    @Override public MapCodec<ColouredHearts> codec() { return CODEC; }
}

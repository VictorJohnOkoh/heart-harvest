package dev.crazycraft.heartharvest;

import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Killing mobs earns lasting hearts, in proportion to the hearts that the mobs had. */
@Mod(HeartHarvest.MOD_ID)
public final class HeartHarvest {
    public static final String MOD_ID = "heart_harvest";
    private static final Identifier BONUS = Identifier.fromNamespaceAndPath(MOD_ID, "earned_hearts");
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MOD_ID);
    /** The mob health that a player has harvested so far. It is saved with the player and outlives death. */
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<Double>> HARVESTED = ATTACHMENTS.register("harvested",
            () -> AttachmentType.builder(() -> 0.0).serialize(Codec.DOUBLE.fieldOf("mob_health")).copyOnDeath().build());

    public HeartHarvest(IEventBus bus) {
        ATTACHMENTS.register(bus);
        // Last, so that a death which another mod prevents earns nothing.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HeartHarvest::killed);
        NeoForge.EVENT_BUS.addListener(HeartHarvest::joined);
        NeoForge.EVENT_BUS.addListener(HeartHarvest::respawned);
    }

    /** Goes by the same credit as experience: arrows, fire and tamed animals count as their owner's kill. */
    private static void killed(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.getKillCredit() instanceof ServerPlayer player)) return;
        double before = player.getData(HARVESTED), after = before + Hearts.harvest(mob.getMaxHealth());
        player.setData(HARVESTED, after);
        if (Hearts.bonus(after) == Hearts.bonus(before)) return;
        double grown = grant(player);
        // New hearts arrive full.
        if (player.isAlive()) player.setHealth((float) (player.getHealth() + grown));
    }

    private static void joined(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) grant(player);
    }

    private static void respawned(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        grant(player);
        // Whoever comes back from the End keeps the health they had.
        if (!event.isEndConquered()) player.setHealth(player.getMaxHealth());
    }

    /** Sets the player's hearts to what they have earned, and returns by how many health points that raised their maximum. */
    private static double grant(ServerPlayer player) {
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        double before = health.getValue();
        int bonus = Hearts.bonus(player.getData(HARVESTED));
        // Permanent, because the game cuts saved health down to the maximum before anybody else can raise it.
        if (bonus > 0) health.addOrReplacePermanentModifier(new AttributeModifier(BONUS, bonus, AttributeModifier.Operation.ADD_VALUE));
        else health.removeModifier(BONUS);
        return health.getValue() - before;
    }
}

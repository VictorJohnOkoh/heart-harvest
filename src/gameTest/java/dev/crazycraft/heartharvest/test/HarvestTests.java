package dev.crazycraft.heartharvest.test;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Each test needs a file of the same name in data/heart_harvest_tests/test_instance. */
@Mod(HarvestTests.MOD_ID)
public final class HarvestTests {
    static final String MOD_ID = "heart_harvest_tests";
    private static final DeferredRegister<Consumer<GameTestHelper>> TESTS = DeferredRegister.create(Registries.TEST_FUNCTION, MOD_ID);

    public HarvestTests(IEventBus bus) {
        TESTS.register("ten_zombies", () -> HarvestTests::tenZombies);
        TESTS.register("share_of_health", () -> HarvestTests::shareOfHealth);
        TESTS.register("no_credit", () -> HarvestTests::noCredit);
        TESTS.register("after_death", () -> HarvestTests::afterDeath);
        TESTS.register(bus);
    }

    private static void tenZombies(GameTestHelper test) {
        var player = player(test);
        player.setHealth(7);
        for (int i = 0; i < 9; i++) slay(player, EntityTypes.ZOMBIE, 0);
        has(test, player, 20, 7, "nine zombies");
        slay(player, EntityTypes.ZOMBIE, 0);
        has(test, player, 21, 8, "ten zombies");
        for (int i = 0; i < 10; i++) slay(player, EntityTypes.ZOMBIE, 0);
        has(test, player, 22, 9, "twenty zombies");
        test.succeed();
    }

    private static void shareOfHealth(GameTestHelper test) {
        var player = player(test);
        slay(player, EntityTypes.COW, 200);
        has(test, player, 21, 21, "a mob of 100 hearts");
        slay(player, EntityTypes.COW, 400);
        has(test, player, 23, 23, "a mob of 200 hearts");
        slay(player, EntityTypes.COW, 800);
        has(test, player, 27, 27, "a mob of 400 hearts");
        slay(player, EntityTypes.COW, 1024);
        has(test, player, 31, 31, "a mob above the limit of two hearts");
        test.succeed();
    }

    private static void noCredit(GameTestHelper test) {
        var player = player(test);
        var cow = spawn(player, EntityTypes.COW, 800);
        cow.hurtServer(player.level(), player.level().damageSources().genericKill(), Float.MAX_VALUE);
        test.assertTrue(cow.isDeadOrDying(), "The cow must be dead");
        has(test, player, 20, 20, "a mob that somebody else killed");
        test.succeed();
    }

    private static void afterDeath(GameTestHelper test) {
        var player = player(test);
        for (int i = 0; i < 5; i++) slay(player, EntityTypes.COW, 800);
        for (int i = 0; i < 5; i++) slay(player, EntityTypes.ZOMBIE, 0);
        has(test, player, 40, 40, "five bosses");
        var players = player.level().getServer().getPlayerList();
        var traveller = players.respawn(player, true, Entity.RemovalReason.CHANGED_DIMENSION);
        has(test, traveller, 40, 40, "the way back from the End");
        traveller.setHealth(0);
        var revived = players.respawn(traveller, false, Entity.RemovalReason.KILLED);
        has(test, revived, 40, 40, "a respawn");
        for (int i = 0; i < 5; i++) slay(revived, EntityTypes.ZOMBIE, 0);
        has(test, revived, 41, 41, "five zombies on either side of a respawn");
        test.succeed();
    }

    private static void has(GameTestHelper test, ServerPlayer player, float most, float health, String after) {
        test.assertTrue(player.getMaxHealth() == most && player.getHealth() == health, "After " + after + " the player has " + player.getHealth()
                + " of " + player.getMaxHealth() + " health, not " + health + " of " + most);
    }

    private static ServerPlayer player(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var at = Vec3.atBottomCenterOf(test.absolutePos(BlockPos.ZERO));
        player.snapTo(at.x, at.y, at.z, 0, 0);
        return player;
    }

    static void slay(ServerPlayer player, EntityType<? extends Mob> type, double health) {
        spawn(player, type, health).hurtServer(player.level(), player.level().damageSources().playerAttack(player), Float.MAX_VALUE);
    }

    /** With 0 it keeps the health that is usual for its kind. */
    private static Mob spawn(ServerPlayer player, EntityType<? extends Mob> type, double health) {
        var mob = type.create(player.level(), EntitySpawnReason.COMMAND);
        mob.snapTo(player.position());
        if (health > 0) {
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
            mob.setHealth((float) health);
        }
        player.level().addFreshEntity(mob);
        return mob;
    }
}

package dev.crazycraft.heartharvest;

/** The arithmetic behind earned hearts and the coloured rows. One health point is half a heart. */
final class Hearts {
    /** Ten hearts. */
    static final int ROW = 20;
    /** Mobs with this much health between them are worth half a heart: ten zombies of 20. */
    static final double MOB_HEALTH_PER_POINT = 200;
    /** Two hearts, the most that a single mob gives, however much health it has. */
    static final double MOST_POINTS_PER_MOB = 4;

    private Hearts() {}

    /** How much of a mob's health counts towards new hearts. */
    static double harvest(double mobHealth) {
        return Math.clamp(mobHealth, 0, MOB_HEALTH_PER_POINT * MOST_POINTS_PER_MOB);
    }

    /** The health points earned with everything harvested so far. What is left over counts towards the next one. */
    static int bonus(double harvested) {
        // Mobs may have uneven health, and adding that up must not fall short by a rounding error.
        return (int) (harvested / MOB_HEALTH_PER_POINT + 1e-6);
    }

    /** The row that the last health point is in, counted from 1. */
    static int row(int health) {
        return Math.max(1, (health + ROW - 1) / ROW);
    }

    /** How many health points are left in that row. */
    static int inRow(int health) {
        return health - (row(health) - 1) * ROW;
    }
}

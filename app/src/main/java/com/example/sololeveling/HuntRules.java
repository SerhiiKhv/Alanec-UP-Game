package com.example.sololeveling;

/** Hunt windows have their own saved cursor. Skipping a window never queues another reward. */
final class HuntRules {
    static final long PERIOD = 72L * 3600000L;
    static final long DURATION = 48L * 3600000L;

    private HuntRules() {}

    static long nextWindow(long cursor, long now) {
        if (cursor <= 0) return now + PERIOD;
        if (now < cursor) return cursor;
        return cursor + ((now - cursor) / PERIOD + 1) * PERIOD;
    }

    static int region(long start) {
        return (int) Math.floorMod(Math.floorDiv(start, PERIOD), 5L);
    }

    static int craftCost(int tier) { return 2 + 2 * tier; }
    static int upgradeCost(int tier, int current) { return 2 + tier + current; }

    static boolean affordable(int level, int requiredLevel, int gold, int price, int count, int cost) {
        return level >= requiredLevel && price > 0 && cost > 0 && gold >= price && count >= cost;
    }
}

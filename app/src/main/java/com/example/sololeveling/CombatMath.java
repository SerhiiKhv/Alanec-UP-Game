package com.example.sololeveling;

/** All direct hits and previews use this exact curve. Rolls are uniform on [0, 1). */
public final class CombatMath {
    private CombatMath() {}
    public static double typed(double value, int resistance) {
        return value * (1 - resistance / 100.0);
    }

    public static double power(double base, double multiplier, double defense,
                               double boost, double weakness, double exposed, double guard, int resistance) {
        double armor = Math.max(.2, 100.0 / (100.0 + Math.max(0, defense)));
        return typed(base * multiplier * armor * (1 + boost) * (1 - Math.min(.65, weakness))
                * (1 + exposed) * (1 - Math.min(.65, guard)), resistance);
    }

    public static int hit(double power, double critical, double roll) {
        return (int)Math.min(Integer.MAX_VALUE, Math.max(1L, Math.round(power * critical * (.95 + roll * .10))));
    }

    public static int tick(int hp, double fraction, double scale) {
        if (fraction <= 0) return 0;
        return Math.max(1, (int)Math.round(hp * Math.min(.20, fraction) * scale));
    }
}

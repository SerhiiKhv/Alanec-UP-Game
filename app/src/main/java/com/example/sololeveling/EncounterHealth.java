package com.example.sololeveling;

/** Encounter HP is fixed by the rift at spawn. No live hero state enters these calculations. */
final class EncounterHealth {
    private EncounterHealth() {}

    static int referenceLevel(RiftType type, int enemyLevel) {
        // Elite/boss spawns get +1. At the level cap, 99 and 100 share the same spawn.
        if (enemyLevel >= 100) return 100;
        switch (type) {
            case ELITE: case BOSS: case ANOMALY: return Math.max(1, enemyLevel - 1);
            default: return Math.max(1, enemyLevel);
        }
    }

    static int referenceHp(int level, long levelXp, double typicalDefense) {
        // ~18 XP per quest, 1 in 4 quests for endurance, 5 points per END.
        long endurance = 10 + levelXp / (18 * 4 * 5);
        return (int) Math.round(100 + 12 * endurance + 8 * level + 10 * typicalDefense);
    }

    private static int soloPercent(RiftType type, EnemyRole role) {
        if (role == EnemyRole.BOSS) {
            switch (type) {
                case BOSS: return 280;
                case WORLD: return 460;
                case ANOMALY: return 610;
                default: throw new IllegalArgumentException("Unknown boss tier");
            }
        }
        if (type == RiftType.ELITE) {
            switch (role) {
                case ASSASSIN: return 130;
                case BERSERK: return 155;
                case TANK: return 180;
                default: throw new IllegalArgumentException("Unknown elite role");
            }
        }
        int bonus = type == RiftType.RARE ? 30 : 0;
        switch (role) {
            case FROST: return 70 + bonus;
            case EMBER: return 85 + bonus;
            case ASSASSIN: return 60 + bonus;
            case MAGE: return 65 + bonus;
            case HEALER: return 70 + bonus;
            case GRUNT: return 75 + bonus;
            case BERSERK: return 80 + bonus;
            case TANK: return 90 + bonus;
            default: throw new IllegalArgumentException("Unknown enemy role");
        }
    }

    private static int waveWeight(EnemyRole role) {
        switch (role) {
            case EMBER: return 130;
            case FROST: return 85;
            case ASSASSIN: return 70;
            case MAGE: return 80;
            case HEALER: return 90;
            case GRUNT: return 100;
            case BERSERK: return 115;
            case TANK: return 160;
            default: throw new IllegalArgumentException("Unknown dungeon role");
        }
    }

    private static final int[] GROUP_PERCENT = {100, 80, 65, 55, 45};

    static int[] allocate(RiftType type, int wave, int reference, EnemyRole[] roles) {
        int[] hp = new int[roles.length];
        if (type == RiftType.DUNGEON) {
            int budget = (int) Math.round(reference * (wave == 1 ? 1.30 : 1.50));
            int total = 0, weight = 0, used = 0;
            for (EnemyRole role : roles) total += waveWeight(role);
            // Round cumulative shares so even a five-enemy wave spends exactly its budget.
            for (int i = 0; i < roles.length; i++) {
                weight += waveWeight(roles[i]);
                int through = (int) Math.round((double) budget * weight / total);
                hp[i] = through - used;
                used = through;
            }
        } else {
            for (int i = 0; i < roles.length; i++) {
                int group = roles[i] == EnemyRole.BOSS ? 100 : GROUP_PERCENT[roles.length - 1];
                hp[i] = (int) Math.round(reference * soloPercent(type, roles[i]) * group / 10000.0);
            }
        }
        return hp;
    }
}

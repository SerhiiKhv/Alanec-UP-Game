package com.example.sololeveling;

/** Display only. Keep achievements and saved counters independent of the current title. */
public final class HeroTitle {
    private HeroTitle() {}

    public static String describe(int str, int end, int intellect, int disc, int streak) {
        int peak = Math.max(Math.max(str, end), Math.max(intellect, disc));
        if (peak <= 0) return "Новачок";
        // Allow a small gap so a single quest doesn't constantly change a mature profile.
        long threshold = (peak * 9L + 9) / 10;
        boolean strong = str >= threshold, enduring = end >= threshold;
        boolean curious = intellect >= threshold, disciplined = disc >= threshold;
        int leaders = (strong ? 1 : 0) + (enduring ? 1 : 0)
                + (curious ? 1 : 0) + (disciplined ? 1 : 0);
        boolean seasoned = streak >= 7;
        if (leaders >= 3) return seasoned ? "Майстер рівноваги" : "Універсал";
        if (strong && enduring) return seasoned ? "Незламний атлет" : "Атлет";
        if (strong && curious) return seasoned ? "Воїн-мудрець" : "Воїн-учень";
        if (enduring && curious) return seasoned ? "Невтомний дослідник" : "Дослідник";
        if (disciplined && strong) return seasoned ? "Лицар залізної волі" : "Вартовий";
        if (disciplined && enduring) return seasoned ? "Незламний мандрівник" : "Мандрівник";
        if (disciplined && curious) return seasoned ? "Мудрець" : "Старанний учень";
        if (strong) return seasoned ? "Сталевий воїн" : "Воїн";
        if (enduring) return seasoned ? "Невтомний слідопит" : "Слідопит";
        if (curious) return seasoned ? "Хранитель знань" : "Шукач знань";
        return seasoned ? "Майстер дисципліни" : "Хранитель порядку";
    }
}

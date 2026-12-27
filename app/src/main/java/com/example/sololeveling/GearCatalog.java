package com.example.sololeveling;

import java.util.Random;

/** Stable item variant IDs: 0 = original, 1..10 = universal sets, 11..49 = classes.
 * Rarity and slot are stored separately; never renumber existing IDs.
 */
public final class GearCatalog {
    private GearCatalog() {}
    public static final int ANY = -1, LEGACY = 0, UNIVERSAL = 1;
    public static final int CLASS_COUNT = 13, MAX_VARIANT = 10 + CLASS_COUNT * 3;
    // Match Branch names by key, not ordinal. SECRET is an unlock category, not a class.
    public static final String[] BRANCH_KEYS = {
        "WARRIOR","MAGE","ASSASSIN","GUARD","HEALER","TACTIC","SPELLBLADE","SHADOW",
        "PALADIN","ALCHEMIST","BERSERKER","TIME","ABYSS"
    };
    private static final String[] CLASS = {
        "Воїн","Маг","Ассасин","Захисник","Цілитель","Тактик","Магічний мечник",
        "Тіньовий маг","Паладин","Алхімік","Берсеркер","Володар часу","Володар безодні"
    };
    private static final String[] THEMES = {
        "Сталева варта","Арканум","Безмовний клинок","Бастіон","Світанок","Стратег",
        "Рунна сталь","Нічна завіса","Священний орден","Еліксир","Червона лють","Хронікон","Безодня"
    };
    private static final String[] GRADE = {"I","II","III","IV","V"};
    // Attack, Defense, Mana and Luck. All class bonuses operate on combat equipment only.
    private static final int[][] FOCUS = {{0,1},{2,0},{0,2},{1,2},{2,1},{0,2},
        {0,2},{2,0},{1,0},{2,1},{0,1},{2,0},{2,0}};
    private static final int[] ORIGINAL_MAIN = {0,2,1,0,1,3,2,1};
    private static final int[] ORIGINAL_SEC = {1,3,0,3,2,2,3,2};
    private static final String[][] LOOSE = {
        {"Меч мандрівника","Бойова сокира","Спис","Сабля","Рапіра","Молот","Посох","Жезл","Кинджали","Гримуар"},
        {"Каптур","Шолом з забралом","Корона","Діадема","Маска","Шапель","Капелюх чаклуна","Шолом з гребенем","Обруч","Півмаска"},
        {"Кіраса","Кольчуга","Лати","Шкіряний жакет","Мантія","Плащ","Бригантина","Куртка","Луската броня","Туніка"},
        {"Латні рукавиці","Шкіряні рукавички","Наручі","Рунні рукавички","Кігті","Краги","Обмотки","Печатки","Кастети","Плетені рукавиці"},
        {"Сандалі","Чоботи з пряжкою","Чоботи","Наголінники","Черевики","Рунне взуття","М'які чоботи","Сталеві сабатони","Ходаки","Шкіряні поножі"},
        {"Перстень","Печатка","Кільце з оніксом","Кільце з рубіном","Кільце з сапфіром","Кільце з бурштином","Срібний обруч","Кістяний перстень","Кільце з опалом","Кільце з аметистом"},
        {"Медальйон","Талісман","Кулон","Оберіг","Підвіска","Релікварій","Маятник","Кристал","Печатка на ланцюжку","Намисто"},
        {"Полотняні штани","Шкіряні штани","Штани слідопита","Штани кур’єра","Кольчужні штани","Пластинчасті поножі","Лускаті поножі","Шаровари мага","Штани тіньовика","Королівські поножі"}
    };
    private static final String[][] WEAPONS = {
        {"Меч","Сокира","Молот"},{"Посох","Жезл","Гримуар"},{"Кинджали","Рапіра","Парні кігті"},
        {"Меч і щит","Булава","Піка"},{"Жезл","Кадило","Посох"},{"Спис","Сабля","Арбалет"},
        {"Рунний меч","Рунна глефа","Зачарована рапіра"},{"Тіньовий посох","Клинок тіні","Обсидіановий гримуар"},
        {"Молот і щит","Священний меч","Посох світла"},{"Колби","Алхімічний жезл","Реактивний клинок"},
        {"Дворучна сокира","Дворучний меч","Важкий молот"},{"Хронометр-жезл","Клинок часу","Посох епох"},
        {"Серп безодні","Посох порожнечі","Чорний гримуар"}
    };
    private static final int[][] LOOSE_MAIN={{0,2,0,0,0,1,2,2,0,2},{2,1,2,2,3,1,2,1,3,3},
        {1,1,1,0,2,2,1,0,1,2},{1,0,1,2,0,0,2,3,0,2},
        {3,1,1,1,0,2,0,1,0,1},{3,3,1,0,2,2,3,1,3,2},{2,1,2,1,0,2,3,2,3,3},{1,1,1,3,1,1,1,2,0,1}};

    // Variant 1..10 now identifies a universal set, with no changes to stored item IDs.
    private static final String[] UNIVERSAL_NAMES = {"Далекий шлях","Північний ліс","Рубіж","Багряні піски",
        "Дуель честі","Серце горна","Зелений гай","Полярна зоря","Гадюка","Книга зірок"};
    private static final int[] STEP = {2,3,3,2,3,4,2,3,4,4};
    public static final int FOCUS_BASE = 100;
    public static boolean universalFocus(int id) { return id>FOCUS_BASE && id<=FOCUS_BASE+UNIVERSAL_NAMES.length; }
    public static String universalName(int variant) { return UNIVERSAL_NAMES[variant-1]; }
    public static double universalBonus(int variant, int count) {
        int stage=count>=7?3:count>=5?2:count>=3?1:0;
        return STEP[variant-1]*stage/100.0;
    }

    public static int family(int variant) {
        if (variant <= 0 || variant > MAX_VARIANT) return LEGACY;
        if (variant <= 10) return UNIVERSAL;
        return 2 + (variant - 11) / 3;
    }
    public static int variantNumber(int variant) {
        if (variant <= 10) return Math.max(0, variant);
        return (variant - 11) % 3 + 1;
    }
    public static int variantFor(int family, int index) {
        if (family == LEGACY) return 0;
        if (family == UNIVERSAL) return 1 + Math.floorMod(index,10);
        if (family < 2 || family >= 2 + CLASS_COUNT) return 0;
        return 11 + (family-2)*3 + Math.floorMod(index,3);
    }
    public static String familyName(int family) {
        if (family == LEGACY) return "Класичний комплект";
        if (family == UNIVERSAL) return "Універсальні комплекти";
        if (family == ANY) return "Усі типи";
        if (universalFocus(family)) return universalName(family-FOCUS_BASE);
        return CLASS[family-2];
    }
    public static String setName(int family) { return THEMES[family-2]; }
    public static int classFocus(int family, int index) { return FOCUS[family-2][index]; }
    /** Index of the actual non-weapon shape used in the name and visual catalog. */
    public static int equipmentShapeIndex(int variant) {
        int f = family(variant);
        if (f == LEGACY) return -1;
        if (f == UNIVERSAL) return variant - 1;
        return ((f - 2) * 2 + (variantNumber(variant) - 1) * 3) % 10;
    }
    public static String name(int variant, int tier, int slot) {
        int f = family(variant);
        if (f == LEGACY) return "";
        if (f == UNIVERSAL) return LOOSE[slot][variant-1] + " · " + universalName(variant) + " " + GRADE[tier];
        int i = variantNumber(variant)-1;
        String base = slot==0 ? WEAPONS[f-2][i] : LOOSE[slot][equipmentShapeIndex(variant)];
        return base + " · " + THEMES[f-2] + " " + GRADE[tier];
    }
    public static int primary(int variant, int slot) {
        int f=family(variant);
        if (f==LEGACY) return ORIGINAL_MAIN[slot];
        int v=variantNumber(variant)-1;
        if (f==UNIVERSAL) {
            // Keep weapon/armor roles recognizable; accessories support flexible builds.
            return LOOSE_MAIN[slot][v];
        }
        int a=classFocus(f,0),b=classFocus(f,1);
        if (slot==5) return v==0?3:v==1?a:b;
        if (slot==0 || slot==6) return v==1?b:a;
        if (slot==2 || slot==4 || slot==7) return v==1?b:1;
        return v==2?b:(v==0?a:ORIGINAL_MAIN[slot]);
    }
    public static int secondary(int variant, int slot) {
        if (family(variant)==LEGACY) return ORIGINAL_SEC[slot];
        int f=family(variant), m=primary(variant,slot);
        int s=f==UNIVERSAL?(variantNumber(variant)+slot)%4:classFocus(f,variantNumber(variant)%2);
        if(s==m) s=ORIGINAL_SEC[slot];
        return s==m?(m+1)%4:s;
    }
    // Tier/quality budget stays close to the original. Only luck rings retain the old x1.5 specialization.
    public static double mainFactor(int variant, int slot) {
        int f=family(variant);
        double ring=slot==5 && primary(variant,slot)==3 ? 1.5 : 1.0;
        if(f==LEGACY) return ring;
        if(f==UNIVERSAL) return ring*(.96+.01*(variantNumber(variant)-1));
        return ring*(variantNumber(variant)==1?1.04:variantNumber(variant)==2?.96:1.0);
    }
    public static double secondaryFactor(int variant) {
        if(family(variant)==LEGACY) return 1.0;
        if(family(variant)==UNIVERSAL) return variantNumber(variant)%2==0?.95:1.08;
        return variantNumber(variant)==2?1.12:variantNumber(variant)==1?.94:1.0;
    }
    public static double setBonus(int count) {return count>=7?.12:count>=5?.08:count>=3?.04:0.0;}
    public static int rollVariant(Random rng,int focus,int[] available) {
        if (universalFocus(focus)) return focus-FOCUS_BASE;
        if (focus != ANY && (focus==0 || focus==1 || contains(available,focus)))
            return variantFor(focus,rng.nextInt(focus==1?10:3));
        int draw=rng.nextInt(100);
        if (draw<15) return 0;
        if (draw<50 || available.length==0) return variantFor(1,rng.nextInt(10));
        return variantFor(available[rng.nextInt(available.length)],rng.nextInt(3));
    }
    private static boolean contains(int[] values,int v){ for(int x:values)if(x==v)return true;return false; }
}

package com.example.sololeveling

import kotlin.math.roundToInt

internal enum class SkillKind(val label:String,val capacity:Int) {
    ACTIVE("Активна",4), PASSIVE("Пасивна",2), ULTIMATE("Ультимативна",1)
}
internal enum class Branch(val label: String, val hidden: Boolean = false) {
    WARRIOR("Воїн"), MAGE("Маг"), ASSASSIN("Ассасин"), GUARD("Захисник"), HEALER("Цілитель"), TACTIC("Тактик"),
    SPELLBLADE("Магічний мечник", true), SHADOW("Тіньовий маг", true), PALADIN("Паладин", true), ALCHEMIST("Алхімік", true),
    BERSERKER("Берсерк", true), TIME("Володар часу", true), ABYSS("Володар безодні", true), SECRET("Пробудження", true)
}
internal enum class Effect(val label: String) {
    BURN("Горіння"), BLEED("Кровотеча"), POISON("Отрута"), STUN("Оглушення"), SLOW("Уповільнення"),
    HASTE("Прискорення"), SHIELD("Щит"), REGEN("Регенерація"), POWER("Посилення"), VULNERABLE("Вразливість"),
    SILENCE("Мовчання"), WEAK("Ослаблення"), GUARD("Блок"), FREEZE("Замороження"), BREACH("Пробиття")
}
internal enum class Passive(val label: String) {
    PHYSICAL("Фізична атака"), MAGIC("Магічна атака"), HP("Макс. HP"), MP("Макс. MP"),
    DEFENSE("Захист"), SPEED("Швидкість"), CRIT("Шанс криту"), CRIT_DAMAGE("Крит. шкода"), DODGE("Ухилення"),
    RESIST("Опір ефектам"), LIFESTEAL("Вампіризм"), LOW_HP("Шкода при HP ≤25%"), SURVIVE("Виживання"),
    MANA_REGEN("Регенерація MP"), HEAL("Лікування"), ALL("Усі бойові характеристики")
}
internal data class Skill(
    val id: String, val name: String, val branch: Branch, val tier: Int, val kind: SkillKind,
    val multiplier: Double = 0.0, val magical: Boolean = false, val all: Boolean = false,
    val mana: Int = 0, val cooldown: Int = 0, val effect: Effect? = null, val potency: Double = 0.0,
    val duration: Int = 2, val heal: Double = 0.0, val shield: Double = 0.0, val drain: Double = 0.0,
    val advance: Double = 0.0, val cleanse: Boolean = false, val passive: Passive? = null,
    val previous: String? = null, val requiredLevel: Int = 1, val requiredStat: Int = 10,
    val secret: Boolean = false
) {
    val cost get() = intArrayOf(1, 2, 3, 5, 8)[tier]
    fun upgradeCost(current: Int) = (cost / 2 + current).coerceAtLeast(1)
    fun damage(lv: Int) = multiplier * (1 + 0.12 * (lv - 1))
    fun power(lv: Int) = potency * (1 + 0.12 * (lv - 1))
    fun mp(lv: Int) = if (lv >= 4) (mana * 0.8).roundToInt() else mana
    fun cd(lv: Int) = if (lv == 5) (cooldown - 1).coerceAtLeast(0) else cooldown
    fun description(lv: Int,inBattle:Boolean=false): String {
        val n = lv.coerceIn(1,5)
        fun pc(x: Double) = "${(x * 100).roundToInt()}%"
        return buildList {
            if (!inBattle && multiplier > 0) add("${damageType.label} · ${pc(damage(n))} ${if (magical) "MAG" else "ATK"}" + if (all) " усім" else " одній цілі")
            effect?.takeUnless { inBattle && it.tickType!=null }?.let { add(if(it.disrupts)"${it.label} · $duration ход. · перериває підготовку" else "${it.label} · ${pc(power(n))}, $duration ход.") }
            if(effect==Effect.FREEZE)add("Вогонь розколює лід і завдає на 25% більше шкоди")
            if (heal > 0) add("Лікування ${pc(heal * (1 + .10*(n-1)))} HP")
            if (shield > 0) add("Щит ${pc(shield * (1 + .10*(n-1)))} HP")
            if (drain > 0) add("Вампіризм ${pc(drain)}")
            if (advance > 0) add("Просування ходу ${pc(advance)}")
            if (cleanse) add("Очищення негативних ефектів")
            passive?.let { add(if (it == Passive.SURVIVE) "Один раз за бій смертельний удар залишає 1 HP" else "${it.label} +${pc(power(n))}") }
            if (kind == SkillKind.ACTIVE) add(if(inBattle)"КД ${cd(n)}" else "${mp(n)} MP · КД ${cd(n)}")
            if (!inBattle && kind == SkillKind.ULTIMATE) add("100% енергії")
        }.joinToString(" · ")
    }
}

internal object SkillBook {
    private fun a(id: String, name: String, branch: Branch, tier: Int, dmg: Double = 0.0,
                  magic: Boolean = false, all: Boolean = false, mp: Int = 18, cd: Int = 1,
                  effect: Effect? = null, power: Double = 0.0, dur: Int = 2,
                  heal: Double = 0.0, shield: Double = 0.0, drain: Double = 0.0, advance: Double = 0.0,
                  cleanse: Boolean = false) =
        Skill(id,name,branch,tier,SkillKind.ACTIVE,dmg,magic,all,mp,cd,effect,power,dur,heal,shield,drain,advance,cleanse)
    private fun p(id: String, name: String, b: Branch, t: Int, passive: Passive, power: Double) =
        Skill(id,name,b,t,SkillKind.PASSIVE,potency=power,passive=passive)
    private fun u(id: String, name: String, b: Branch, t: Int, dmg: Double = 0.0, magic: Boolean = false,
                  all: Boolean = true, effect: Effect? = null, power: Double = 0.0, heal: Double = 0.0,
                  shield: Double = 0.0, drain: Double = 0.0, advance: Double = 0.0, cleanse: Boolean = false) =
        Skill(id,name,b,t,SkillKind.ULTIMATE,dmg,magic,all,effect=effect,potency=power,heal=heal,shield=shield,drain=drain,advance=advance,cleanse=cleanse)

    // Three paths within each branch; a player may learn any root.
    private fun chain(list: List<Skill>, hidden: Boolean = false): List<Skill> = list.mapIndexed { i, s ->
        val pos = i % 4
        s.copy(previous = if (pos == 0) null else list[i-1].id,
            requiredLevel = if (hidden) 1 + pos * 3 else intArrayOf(1,3,7,12)[pos] + (i / 4) * 2,
            requiredStat = if (hidden) 10 else intArrayOf(10,11,13,16)[pos])
    }
    private val w = Branch.WARRIOR
    private val m = Branch.MAGE
    private val x = Branch.ASSASSIN
    private val g = Branch.GUARD
    private val h = Branch.HEALER
    private val t = Branch.TACTIC
    private val b = Branch.BERSERKER
    private val q = Branch.SPELLBLADE
    private val s = Branch.SHADOW
    private val l = Branch.PALADIN
    private val k = Branch.ALCHEMIST
    private val z = Branch.TIME
    private val y = Branch.ABYSS
    private val secret = Branch.SECRET
    val skills: List<Skill> = listOf(
        chain(listOf(
            a("w1","Розсічення",w,0,1.55,mp=15), a("w2","Злам броні",w,1,1.25,effect=Effect.VULNERABLE,power=.20),
            p("w3","Майстер клинка",w,2,Passive.PHYSICAL,.15), u("w4","Гнів сталі",w,3,3.5,all=false),
            a("w5","Розмашистий удар",w,0,1.10,all=true,mp=22), a("w6","Розрив",w,1,1.30,effect=Effect.BLEED,power=.08),
            a("w7","Землетрус",w,2,1.45,all=true,mp=32,cd=3,effect=Effect.SLOW,power=.15), u("w8","Буря клинків",w,3,2.6),
            p("w9","Загартований удар",w,0,Passive.PHYSICAL,.08), a("w10","Важкий молот",w,1,1.85,mp=24,cd=2),
            a("w11","Виклик",w,2,1.35,effect=Effect.WEAK,power=.25,mp=25), u("w12","Клинок світанку",w,3,3.0,all=false,heal=.15)
        )),
        chain(listOf(
            a("m1","Іскра",m,0,1.60,magic=true,mp=14), a("m2","Вогняний спис",m,1,1.45,magic=true,effect=Effect.BURN,power=.07),
            p("m3","Арканна міць",m,2,Passive.MAGIC,.15), u("m4","Метеор",m,3,2.75,magic=true,effect=Effect.BURN,power=.05),
            a("m5","Льодяні уламки",m,0,1.05,magic=true,all=true,mp=20), a("m6","Мороз",m,1,1.15,magic=true,effect=Effect.SLOW,power=.25),
            a("m7","Крижані кайдани",m,2,1.25,magic=true,mp=30,cd=3,effect=Effect.FREEZE,power=1.0,dur=1), u("m8","Вічна зима",m,3,2.30,magic=true,effect=Effect.SLOW,power=.25),
            p("m9","Джерело мани",m,0,Passive.MP,.12), a("m10","Пульс ефіру",m,1,1.70,magic=true,mp=20),
            p("m11","Медитація",m,2,Passive.MANA_REGEN,.04), u("m12","Зоряний розлам",m,3,3.65,magic=true,all=false)
        )),
        chain(listOf(
            a("x1","Швидкий клинок",x,0,1.25,mp=12,advance=.20), a("x2","Тіньовий поріз",x,1,1.40,effect=Effect.BLEED,power=.08),
            p("x3","Фантом",x,2,Passive.DODGE,.10), u("x4","Мить тіні",x,3,3.15,all=false,advance=.40),
            p("x5","Точний погляд",x,0,Passive.CRIT,.07), a("x6","Отруєне лезо",x,1,1.25,effect=Effect.POISON,power=.075,dur=3),
            p("x7","Смертельна точність",x,2,Passive.CRIT_DAMAGE,.35), u("x8","Танець примар",x,3,2.60),
            a("x9","Стрімкий рух",x,0,effect=Effect.HASTE,power=.22,mp=10), p("x10","Рефлекси",x,1,Passive.SPEED,.12),
            a("x11","Удар у нерв",x,2,1.20,effect=Effect.STUN,power=1.0,dur=1,mp=30,cd=3), u("x12","Нічний мисливець",x,3,3.4,all=false,effect=Effect.VULNERABLE,power=.25)
        )),
        chain(listOf(
            a("g1","Магічний бар'єр",g,0,shield=.22,mp=15,cd=2), p("g2","Міць стража",g,1,Passive.DEFENSE,.18),
            a("g3","Кам'яна шкіра",g,2,shield=.35,mp=30,cd=3), u("g4","Неприступна фортеця",g,3,shield=.65,cleanse=true),
            a("g5","Удар щитом",g,0,1.15,effect=Effect.WEAK,power=.18,mp=15), a("g6","Вартовий",g,1,effect=Effect.GUARD,power=.55,mp=18),
            p("g7","Титан",g,2,Passive.HP,.18), u("g8","Падіння бастіону",g,3,2.2,shield=.30),
            p("g9","Стійкість",g,0,Passive.RESIST,.12), a("g10","Відбиття",g,1,1.3,shield=.15,mp=22),
            a("g11","Залізний заслін",g,2,shield=.30,cleanse=true,mp=30,cd=3), u("g12","Останній рубіж",g,3,heal=.35,shield=.40)
        )),
        chain(listOf(
            a("h1","Лікувальне світло",h,0,heal=.20,mp=20,cd=2), a("h2","Відновлення",h,1,effect=Effect.REGEN,power=.07,dur=3,mp=18,cd=2),
            p("h3","Цілюща аура",h,2,Passive.HEAL,.25), u("h4","Благодать",h,3,heal=.55,cleanse=true),
            a("h5","Промінь",h,0,1.25,magic=true,heal=.06,mp=17), a("h6","Пульс життя",h,1,1.1,magic=true,all=true,heal=.10,mp=25),
            a("h7","Світло очищення",h,2,heal=.28,cleanse=true,mp=30,cd=3), u("h8","Нове життя",h,3,2.0,magic=true,heal=.35),
            p("h9","Життєва сила",h,0,Passive.HP,.08), p("h10","Приплив",h,1,Passive.MANA_REGEN,.025),
            a("h11","Захисне світло",h,2,heal=.20,shield=.20,mp=28,cd=2), u("h12","Сонячний оберіг",h,3,heal=.35,shield=.45)
        )),
        chain(listOf(
            a("t1","Мітка",t,0,.80,effect=Effect.VULNERABLE,power=.25,mp=12), a("t2","Саботаж",t,1,1.15,effect=Effect.WEAK,power=.28,mp=15),
            a("t3","Дезорієнтація",t,2,1.10,all=true,effect=Effect.SLOW,power=.22,mp=26,cd=3), u("t4","Злам формації",t,3,2.3,effect=Effect.VULNERABLE,power=.30),
            a("t5","Тиша",t,0,.90,magic=true,effect=Effect.SILENCE,power=1.0,mp=14), p("t6","Розрахунок",t,1,Passive.CRIT,.10),
            a("t7","Пастка",t,2,1.15,effect=Effect.STUN,power=1.0,dur=1,mp=28,cd=3), u("t8","Зупинка наступу",t,3,2.2,effect=Effect.WEAK,power=.30),
            a("t9","Бойовий план",t,0,effect=Effect.POWER,power=.20,mp=12), p("t10","Ініціатива",t,1,Passive.SPEED,.13),
            a("t11","Перегрупування",t,2,shield=.18,advance=.35,cleanse=true,mp=25,cd=2), u("t12","Досконалий план",t,3,2.2,advance=.35,shield=.25)
        )),
        chain(listOf(a("q1","Рунний меч",q,2,1.8,magic=true,mp=20,effect=Effect.VULNERABLE,power=.15),p("q2","Подвійне мистецтво",q,2,Passive.ALL,.08),a("q3","Арканне розсічення",q,3,1.65,magic=true,all=true,mp=28,cd=2),u("q4","Ефірний клинок",q,4,3.8,magic=true,all=false,shield=.20)),true),
        chain(listOf(a("s1","Тіньовий імпульс",s,2,1.55,magic=true,advance=.30),p("s2","Безтілесність",s,2,Passive.DODGE,.14),a("s3","Сутінковий вихор",s,3,1.50,magic=true,all=true,effect=Effect.SILENCE,power=1.0,mp=30,cd=3),u("s4","Погаслі зорі",s,4,2.9,magic=true,advance=.30)),true),
        chain(listOf(a("l1","Священний щит",l,2,heal=.15,shield=.30,mp=24,cd=2),p("l2","Клятва",l,2,Passive.RESIST,.22),a("l3","Кара світлом",l,3,1.8,magic=true,shield=.20,mp=28,cd=2),u("l4","Суд світанку",l,4,2.7,magic=true,heal=.30,shield=.20)),true),
        chain(listOf(a("k1","Еліксир",k,2,heal=.30,cleanse=true,mp=25,cd=2),a("k2","Їдкий туман",k,2,.95,all=true,effect=Effect.POISON,power=.09,dur=3,mp=25),p("k3","Каталізатор",k,3,Passive.MANA_REGEN,.06),u("k4","Велика трансмутація",k,4,2.4,magic=true,heal=.30,effect=Effect.VULNERABLE,power=.25)),true),
        chain(listOf(a("b1","Розлючений удар",b,2,2.05,mp=22,cd=2),p("b2","Лють",b,2,Passive.LOW_HP,.28),a("b3","Кривава буря",b,3,1.50,all=true,drain=.20,mp=30,cd=2),u("b4","Нескорений",b,4,4.0,all=false,drain=.25)),true),
        chain(listOf(a("z1","Зсув часу",z,2,1.25,magic=true,advance=.45,mp=25,cd=2),p("z2","Плинність",z,3,Passive.SPEED,.20),a("z3","Затримка",z,3,1.1,magic=true,all=true,effect=Effect.SLOW,power=.35,mp=32,cd=3),u("z4","Розрив часу",z,4,2.6,magic=true,advance=.55)),true),
        chain(listOf(a("y1","Нічне поглинання",y,2,1.55,magic=true,drain=.25,mp=25),p("y2","Голод безодні",y,3,Passive.LIFESTEAL,.15),a("y3","Порожнеча",y,3,1.55,magic=true,all=true,effect=Effect.WEAK,power=.22,mp=32,cd=3),u("y4","Кінець світла",y,4,3.25,magic=true,drain=.25)),true),
        listOf(
            p("blood_will","Кривава воля",secret,2,Passive.LOW_HP,.20),
            p("mind","Пробудження розуму",secret,3,Passive.MAGIC,.18),
            p("unyielding","Незламність",secret,2,Passive.SURVIVE,1.0),
            u("abyss","Поглинання безодні",secret,4,3.0,magic=true,drain=.20),
            a("shadow_step","Крок крізь тінь",secret,3,1.4,advance=.30,mp=18,cd=2),
            p("will","Воля до розвитку",secret,4,Passive.ALL,.05),
            a("warden_mark","Знак вартового",secret,2,1.35,effect=Effect.WEAK,power=.20,shield=.12,mp=22),
            u("world_echo","Відлуння титана",secret,3,2.50,shield=.25)
        ).map { it.copy(secret=true) }
    ).flatten()
    val byId = skills.associateBy { it.id }
    val hints = listOf(
        "Тричі переможи сильного супротивника, коли життя висить на волосині.",
        "Сто мовних завдань запалюють іскру в розумі.",
        "Щит, піднятий перед могутнім ворогом, виховує незламну волю.",
        "Безодня відкривається тому, хто здолав її вартового та розвинув розум і тіло.",
        "Лише той, хто вміє зникати між ударами, знайде шлях тіні.",
        "Сто повністю виконаних днів — сила звички, а не випадковості.",
        "Коли сила тіла зрівняється із силою розуму, клинок стане провідником магії.",
        "Невідомі шляхи з'являються там, де перетинаються різні мистецтва."
    )
}

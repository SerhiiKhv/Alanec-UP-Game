class_name GearCatalog
## Незмінні номери комплектів: 0 класичний, 1..10 універсальні, 11..49 класові.
## Рідкість і слот зберігаються окремо. Наявні номери не можна перенумеровувати.

const ANY := -1
const LEGACY := 0
const UNIVERSAL := 1
const CLASS_COUNT := 13
const MAX_VARIANT := 49
const FOCUS_BASE := 100

enum Stat { ATK, DEF, MP, LCK }
const STAT_NAMES := ["Атака", "Захист", "Мана", "Удача"]

const BRANCH_KEYS := ["WARRIOR", "MAGE", "ASSASSIN", "GUARD", "HEALER", "TACTIC", "SPELLBLADE", "SHADOW", "PALADIN", "ALCHEMIST", "BERSERKER", "TIME", "ABYSS"]
const CLASS := ["Воїн", "Маг", "Ассасин", "Захисник", "Цілитель", "Тактик", "Магічний мечник",
	"Тіньовий маг", "Паладин", "Алхімік", "Берсеркер", "Володар часу", "Володар безодні"]
const THEMES := ["Сталева варта", "Арканум", "Безмовний клинок", "Бастіон", "Світанок", "Стратег",
	"Рунна сталь", "Нічна завіса", "Священний орден", "Еліксир", "Червона лють", "Хронікон", "Безодня"]
const GRADE := ["I", "II", "III", "IV", "V"]
const FOCUS := [[0, 1], [2, 0], [0, 2], [1, 2], [2, 1], [0, 2], [0, 2], [2, 0], [1, 0], [2, 1], [0, 1], [2, 0], [2, 0]]
const ORIGINAL_MAIN := [0, 2, 1, 0, 1, 3, 2, 1]
const ORIGINAL_SEC := [1, 3, 0, 3, 2, 2, 3, 2]
const LOOSE := [
	["Меч мандрівника", "Бойова сокира", "Спис", "Сабля", "Рапіра", "Молот", "Посох", "Жезл", "Кинджали", "Гримуар"],
	["Каптур", "Шолом з забралом", "Корона", "Діадема", "Маска", "Шапель", "Капелюх чаклуна", "Шолом з гребенем", "Обруч", "Півмаска"],
	["Кіраса", "Кольчуга", "Лати", "Шкіряний жакет", "Мантія", "Плащ", "Бригантина", "Куртка", "Луската броня", "Туніка"],
	["Латні рукавиці", "Шкіряні рукавички", "Наручі", "Рунні рукавички", "Кігті", "Краги", "Обмотки", "Печатки", "Кастети", "Плетені рукавиці"],
	["Сандалі", "Чоботи з пряжкою", "Чоботи", "Наголінники", "Черевики", "Рунне взуття", "М'які чоботи", "Сталеві сабатони", "Ходаки", "Шкіряні поножі"],
	["Перстень", "Печатка", "Кільце з оніксом", "Кільце з рубіном", "Кільце з сапфіром", "Кільце з бурштином", "Срібний обруч", "Кістяний перстень", "Кільце з опалом", "Кільце з аметистом"],
	["Медальйон", "Талісман", "Кулон", "Оберіг", "Підвіска", "Релікварій", "Маятник", "Кристал", "Печатка на ланцюжку", "Намисто"],
	["Полотняні штани", "Шкіряні штани", "Штани слідопита", "Штани кур’єра", "Кольчужні штани", "Пластинчасті поножі", "Лускаті поножі", "Шаровари мага", "Штани тіньовика", "Королівські поножі"],
]
const WEAPONS := [
	["Меч", "Сокира", "Молот"], ["Посох", "Жезл", "Гримуар"], ["Кинджали", "Рапіра", "Парні кігті"],
	["Меч і щит", "Булава", "Піка"], ["Жезл", "Кадило", "Посох"], ["Спис", "Сабля", "Арбалет"],
	["Рунний меч", "Рунна глефа", "Зачарована рапіра"], ["Тіньовий посох", "Клинок тіні", "Обсидіановий гримуар"],
	["Молот і щит", "Священний меч", "Посох світла"], ["Колби", "Алхімічний жезл", "Реактивний клинок"],
	["Дворучна сокира", "Дворучний меч", "Важкий молот"], ["Хронометр-жезл", "Клинок часу", "Посох епох"],
	["Серп безодні", "Посох порожнечі", "Чорний гримуар"],
]
const LOOSE_MAIN := [[0, 2, 0, 0, 0, 1, 2, 2, 0, 2], [2, 1, 2, 2, 3, 1, 2, 1, 3, 3],
	[1, 1, 1, 0, 2, 2, 1, 0, 1, 2], [1, 0, 1, 2, 0, 0, 2, 3, 0, 2],
	[3, 1, 1, 1, 0, 2, 0, 1, 0, 1], [3, 3, 1, 0, 2, 2, 3, 1, 3, 2], [2, 1, 2, 1, 0, 2, 3, 2, 3, 3], [1, 1, 1, 3, 1, 1, 1, 2, 0, 1]]
const UNIVERSAL_NAMES := ["Далекий шлях", "Північний ліс", "Рубіж", "Багряні піски",
	"Дуель честі", "Серце горна", "Зелений гай", "Полярна зоря", "Гадюка", "Книга зірок"]
const STEP := [2, 3, 3, 2, 3, 4, 2, 3, 4, 4]

const WEAPON_ART := ["sword", "axe", "hammer", "staff", "wand", "grimoire", "daggers", "rapier", "claws", "sword_shield",
	"mace", "pike", "censer", "spear", "saber", "crossbow", "glaive", "shadow_blade", "hammer_shield", "vials",
	"great_axe", "great_sword", "clock_wand", "scythe", "heavy_hammer"]
const UNIVERSAL_WEAPONS := [0, 1, 13, 14, 7, 2, 3, 4, 6, 5]
const CLASS_WEAPONS := [[0, 1, 2], [3, 4, 5], [6, 7, 8], [9, 10, 11], [4, 12, 3], [13, 14, 15], [0, 16, 7],
	[3, 17, 5], [18, 0, 3], [19, 4, 17], [20, 21, 24], [22, 17, 3], [23, 3, 5]]


static func universal_focus(id: int) -> bool:
	return id > FOCUS_BASE and id <= FOCUS_BASE + UNIVERSAL_NAMES.size()


static func universal_bonus(variant: int, count: int) -> float:
	var stage := 3 if count >= 7 else 2 if count >= 5 else 1 if count >= 3 else 0
	return STEP[variant - 1] * stage / 100.0


static func set_bonus(count: int) -> float:
	return .12 if count >= 7 else .08 if count >= 5 else .04 if count >= 3 else 0.0


static func family(variant: int) -> int:
	if variant <= 0 or variant > MAX_VARIANT:
		return LEGACY
	return UNIVERSAL if variant <= 10 else 2 + (variant - 11) / 3


static func variant_number(variant: int) -> int:
	return maxi(0, variant) if variant <= 10 else (variant - 11) % 3 + 1


static func variant_for(fam: int, index: int) -> int:
	if fam == UNIVERSAL:
		return 1 + posmod(index, 10)
	if fam < 2 or fam >= 2 + CLASS_COUNT:
		return 0
	return 11 + (fam - 2) * 3 + posmod(index, 3)


static func family_name(fam: int) -> String:
	if fam == LEGACY:
		return "Класичний комплект"
	if fam == UNIVERSAL:
		return "Універсальні комплекти"
	if fam == ANY:
		return "Усі типи"
	return UNIVERSAL_NAMES[fam - FOCUS_BASE - 1] if universal_focus(fam) else CLASS[fam - 2]


static func shape(variant: int) -> int:
	match family(variant):
		LEGACY:
			return -1
		UNIVERSAL:
			return variant - 1
	return ((family(variant) - 2) * 2 + (variant_number(variant) - 1) * 3) % 10


static func item_name(variant: int, tier: int, slot: int) -> String:
	var f := family(variant)
	if f == UNIVERSAL:
		return "%s · %s %s" % [LOOSE[slot][variant - 1], UNIVERSAL_NAMES[variant - 1], GRADE[tier]]
	var base: String = WEAPONS[f - 2][variant_number(variant) - 1] if slot == 0 else LOOSE[slot][shape(variant)]
	return "%s · %s %s" % [base, THEMES[f - 2], GRADE[tier]]


static func primary(variant: int, slot: int) -> int:
	var f := family(variant)
	if f == LEGACY:
		return ORIGINAL_MAIN[slot]
	var v := variant_number(variant) - 1
	if f == UNIVERSAL:
		return LOOSE_MAIN[slot][v]
	var a: int = FOCUS[f - 2][0]
	var b: int = FOCUS[f - 2][1]
	match slot:
		5:
			return [3, a, b][v]
		0, 6:
			return b if v == 1 else a
		2, 4, 7:
			return b if v == 1 else 1
	return b if v == 2 else a if v == 0 else ORIGINAL_MAIN[slot]


static func secondary(variant: int, slot: int) -> int:
	var f := family(variant)
	if f == LEGACY:
		return ORIGINAL_SEC[slot]
	var m := primary(variant, slot)
	var s: int = (variant_number(variant) + slot) % 4 if f == UNIVERSAL else FOCUS[f - 2][variant_number(variant) % 2]
	if s == m:
		s = ORIGINAL_SEC[slot]
	return (m + 1) % 4 if s == m else s


static func main_factor(variant: int, slot: int) -> float:
	var ring := 1.5 if slot == 5 and primary(variant, slot) == Stat.LCK else 1.0
	var n := variant_number(variant)
	match family(variant):
		LEGACY:
			return ring
		UNIVERSAL:
			return ring * (.96 + .01 * (n - 1))
	return ring * [1.04, .96, 1.0][n - 1]


static func secondary_factor(variant: int) -> float:
	var n := variant_number(variant)
	match family(variant):
		LEGACY:
			return 1.0
		UNIVERSAL:
			return .95 if n % 2 == 0 else 1.08
	return [.94, 1.12, 1.0][n - 1]


## Назва малюнка для класових і універсальних речей.
static func art(variant: int, slot: int) -> String:
	var f := family(variant)
	if f == LEGACY:
		return ""
	if slot == 7:
		return "trousers_%d" % shape(variant)
	if slot != 0:
		return "gear_art_slot%d_%d" % [slot, shape(variant)]
	var i := variant_number(variant) - 1
	return "gear_art_" + WEAPON_ART[UNIVERSAL_WEAPONS[i] if f == UNIVERSAL else CLASS_WEAPONS[f - 2][i]]

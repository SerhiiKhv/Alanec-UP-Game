class_name Item
extends RefCounted
## Одна річ. Код збереження: id:слот:рідкість:якість:покращення:міцність:одягнено[:варіант].

const TIERS := ["Звичайний", "Рідкісний", "Епічний", "Легендарний", "Міфічний"]
const SETS := ["Новачок", "Мисливець", "Страж", "Тінь-Монарх", "Монарх"]
const SLOTS := ["Зброя", "Шолом", "Броня", "Рукавиці", "Взуття", "Кільце", "Амулет", "Штани"]
const MAIN := [2.0, 4.0, 7.0, 11.0, 16.0]
const SECOND := [0.0, 1.0, 2.0, 4.0, 6.0]
const PRICE := [200, 900, 4000, 14000, 30000]
const SHARDS := [1, 4, 15, 50, 150]
const MIN_LEVEL := [0, 10, 25, 45, 70]
const NAMES := [
	["Кинджал новачка", "Каптур новачка", "Шкіряний жилет", "Рукавиці новачка", "Чоботи новачка", "Залізне кільце", "Кулон новачка", "Штани новачка"],
	["Кинджал мисливця", "Шолом мисливця", "Нагрудник мисливця", "Рукавиці мисливця", "Чоботи мисливця", "Перстень мисливця", "Амулет мисливця", "Штани мисливця"],
	["Клинок Стража", "Шолом Стража", "Обладунок Стража", "Рукавиці Стража", "Наголінники Стража", "Перстень Стража", "Амулет Стража", "Поножі Стража"],
	["Клинок Тіні-Монарха", "Корона Тіні", "Броня Тіні", "Кігті Тіні", "Чоботи Тіні", "Перстень Тіні", "Амулет Тіні", "Штани Тіні"],
	["Клинок Монарха", "Корона Монарха", "Обладунок Монарха", "Рукавиці Монарха", "Чоботи Монарха", "Перстень Монарха", "Амулет Монарха", "Поножі Монарха"],
]
const PASSIVES := ["Мисливець на босів", "Золотий слід", "Загартування", "Критичний день",
	"Торговець", "Удача монарха", "Полум'я серії", "Міцні шви"]
const PASSIVE_VALUES := [[.10, .15, .25], [.05, .08, .12], [.25, .40, .60], [.10, .15, .25],
	[.03, .05, .08], [.04, .07, .10], [.005, .008, .012], [.03, .05, .08]]
const FLAME_CAP := [.05, .08, .12]
const UPGRADE_GOLD := [.10, .15, .20, .30, .45]
const UPGRADE_SHARDS := [1.0, 1.5, 2.0, 3.0, 4.0]
const OLD_ART := ["common", "rare", "epic", "legendary", "mythic"]
const OLD_SLOT := ["weapon", "helm", "armor", "gloves", "boots", "ring", "amulet"]
const OLD_TROUSERS := [0, 2, 5, 8, 9]

var id := 0
var slot := 0
var tier := 0
var quality := 100
var upgrade := 0
var wear := 100
var worn := false
var variant := 0

var family: int:
	get: return GearCatalog.family(variant)
var main_stat: int:
	get: return GearCatalog.primary(variant, slot)
var second_stat: int:
	get: return GearCatalog.secondary(variant, slot)
var main: float:
	get: return MAIN[tier] * GearCatalog.main_factor(variant, slot) * (quality / 100.0 * (1.0 + .08 * upgrade))
var second: float:
	get: return SECOND[tier] * GearCatalog.secondary_factor(variant) * (quality / 100.0 * (1.0 + .08 * upgrade))
var broken: bool:
	get: return tier >= 1 and wear <= 0
## Номер моделі в каталозі примірочної.
var model: int:
	get: return variant * 40 + tier * 8 + slot


static func make(id_: int, slot_: int, tier_: int, quality_ := 100, variant_ := 0) -> Item:
	var i := Item.new()
	i.id = id_
	i.slot = slot_
	i.tier = tier_
	i.quality = quality_
	i.variant = variant_
	return i


static func decode(text: String) -> Item:
	var p := text.split(":")
	if p.size() < 7:
		return null
	for k in 6:
		if not p[k].is_valid_int():
			return null
	var i := make(p[0].to_int(), p[1].to_int(), p[2].to_int(), p[3].to_int())
	i.upgrade = p[4].to_int()
	i.wear = p[5].to_int()
	i.worn = p[6] == "1"
	if p.size() > 7 and p[7].is_valid_int():
		i.variant = clampi(p[7].to_int(), 0, GearCatalog.MAX_VARIANT)
	return i


func encode() -> String:
	var s := "%d:%d:%d:%d:%d:%d:%d" % [id, slot, tier, quality, upgrade, wear, int(worn)]
	return s if variant == 0 else s + ":%d" % variant


func copy() -> Item:
	return decode(encode())


func title() -> String:
	return NAMES[tier][slot] if family == GearCatalog.LEGACY else GearCatalog.item_name(variant, tier, slot)


func family_label() -> String:
	match family:
		GearCatalog.LEGACY:
			return "Комплект «%s»" % SETS[tier]
		GearCatalog.UNIVERSAL:
			return "Універсальний комплект «%s»" % GearCatalog.UNIVERSAL_NAMES[variant - 1]
	return "%s · комплект «%s»" % [GearCatalog.family_name(family), GearCatalog.THEMES[family - 2]]


func stat_text() -> String:
	var s := "%s +%s" % [GearCatalog.STAT_NAMES[main_stat], Say.tenth(main)]
	return s + "  •  %s +%s" % [GearCatalog.STAT_NAMES[second_stat], Say.tenth(second)] if second > 0 else s


func passive_body() -> String:
	if tier < 2:
		return ""
	var v := Say.percent(PASSIVE_VALUES[slot][tier - 2])
	match slot:
		0:
			return "+%s золота за реальні випробування; +%s бойового XP за ігрових босів" % [v, v]
		1:
			return "+%s золота" % v
		2, 7:
			return "−%s втрати міцності" % v
		3:
			return "%s шанс подвоїти золото ідеального дня" % v
		4:
			return "−%s ціни в магазині" % v
		5:
			return "+%s удачі" % v
	return "+%s бойового XP за кожен день серії (до %s)" % [v, Say.percent(FLAME_CAP[tier - 2])]


func passive_text() -> String:
	if tier < 2:
		return ""
	return "%s: %s%s" % [PASSIVES[slot], passive_body(), ["", " (потрібна серія 3+ дн.)", " (потрібна серія 7+ дн.)"][tier - 2]]


func art() -> String:
	if family == GearCatalog.LEGACY:
		return "trousers_%d" % OLD_TROUSERS[tier] if slot == 7 else "item_%s_%s" % [OLD_ART[tier], OLD_SLOT[slot]]
	var n := GearCatalog.art(variant, slot)
	if slot != 7 and tier <= 1:
		return n.replace("gear_art_", "gear_basic_")
	return n.replace("gear_art_", "gear_myth_") if slot == 0 and tier == 4 else n


func sell_price() -> int:
	return 0 if tier >= 4 else Say.round_up(PRICE[tier] * .25)


func repair_price() -> int:
	return 0 if tier < 1 or wear >= 100 else Say.round_up(PRICE[tier] * .15 * (100 - wear) / 100.0)


## Золото й уламки за наступне покращення; (0, 0), коли межу досягнуто.
func upgrade_price() -> Vector2i:
	if upgrade >= 5:
		return Vector2i.ZERO
	return Vector2i(Say.round_up(PRICE[tier] * UPGRADE_GOLD[upgrade]), ceili(SHARDS[tier] * UPGRADE_SHARDS[upgrade]))

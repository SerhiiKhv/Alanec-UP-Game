class_name Look
extends RefCounted
## 28 образів героя та дорожній одяг. Образ залежить від чотирьох справних речей комплекту.

const NEED := 4
## Ключ, око, відблиск металу (частки малюнка), зброя (від осі ступень, у висотах постаті).
const TABLE := [
	["PLAIN", Vector2(0.5625, 0.0586), Vector2(0.4443, 0.1738), Vector2(-0.1510, 0.5469)],
	["NOVICE", Vector2(0.5945, 0.0579), Vector2(0.4438, 0.2169), Vector2(0.0938, 0.4323)],
	["HUNTER", Vector2(0.6205, 0.0615), Vector2(0.4785, 0.1991), Vector2(0.1198, 0.5104)],
	["WARDEN", Vector2(0.6024, 0.0626), Vector2(0.4451, 0.1957), Vector2(0.1250, 0.4896)],
	["NOCTURNE", Vector2(0.6398, 0.0605), Vector2(0.4352, 0.2016), Vector2(0.1302, 0.5000)],
	["MONARCH", Vector2(0.6086, 0.0616), Vector2(0.4200, 0.1904), Vector2(0.1250, 0.4948)],
	["WARRIOR", Vector2(0.6156, 0.0543), Vector2(0.4595, 0.1944), Vector2(0.0885, 0.4531)],
	["MAGE", Vector2(0.5974, 0.0593), Vector2(0.4153, 0.1969), Vector2(0.1198, 0.1094)],
	["ASSASSIN", Vector2(0.5848, 0.0593), Vector2(0.4838, 0.2304), Vector2(0.1198, 0.5156)],
	["GUARD", Vector2(0.5653, 0.0554), Vector2(0.4176, 0.1933), Vector2(-0.1042, 0.7500)],
	["HEALER", Vector2(0.5983, 0.0553), Vector2(0.4903, 0.1879), Vector2(0.1146, 0.1198)],
	["TACTIC", Vector2(0.5072, 0.0554), Vector2(0.3429, 0.1944), Vector2(0.0417, 0.7448)],
	["SPELLBLADE", Vector2(0.5915, 0.0548), Vector2(0.4634, 0.1866), Vector2(0.0990, 0.4375)],
	["SHADOW", Vector2(0.5753, 0.0557), Vector2(0.4247, 0.1854), Vector2(0.1094, 0.1250)],
	["PALADIN", Vector2(0.6070, 0.0605), Vector2(0.4173, 0.1915), Vector2(0.1510, 0.3594)],
	["ALCHEMIST", Vector2(0.5908, 0.0548), Vector2(0.4369, 0.1917), Vector2(0.0990, 0.2969)],
	["BERSERKER", Vector2(0.5303, 0.0592), Vector2(0.3429, 0.2123), Vector2(0.1198, 0.8542)],
	["TIME", Vector2(0.5314, 0.0585), Vector2(0.3400, 0.1857), Vector2(0.1094, 0.1250)],
	["ABYSS", Vector2(0.6169, 0.0559), Vector2(0.6028, 0.2030), Vector2(0.1094, 0.4271)],
	["VOYAGER", Vector2(0.6288, 0.0562), Vector2(0.6656, 0.2041), Vector2(0.1094, 0.4375)],
	["TIMBER", Vector2(0.5559, 0.0561), Vector2(0.4161, 0.2017), Vector2(0.1094, 0.2552)],
	["LANCE", Vector2(0.5475, 0.0971), Vector2(0.4304, 0.2231), Vector2(0.0885, 0.1042)],
	["DUNE", Vector2(0.6212, 0.0572), Vector2(0.5303, 0.1855), Vector2(0.1198, 0.4896)],
	["DUELIST", Vector2(0.5773, 0.0572), Vector2(0.5710, 0.1575), Vector2(0.1042, 0.4740)],
	["FORGE", Vector2(0.5457, 0.0583), Vector2(0.4700, 0.2298), Vector2(0.0990, 0.9010)],
	["SAGE", Vector2(0.4801, 0.0572), Vector2(0.4801, 0.2050), Vector2(0.1146, 0.1250)],
	["FROSTWAND", Vector2(0.5698, 0.0578), Vector2(0.4131, 0.1981), Vector2(0.1146, 0.1146)],
	["VIPER", Vector2(0.5747, 0.0588), Vector2(0.4253, 0.2023), Vector2(0.1250, 0.5312)],
	["SCRIBE", Vector2(0.5538, 0.0577), Vector2(0.3844, 0.1897), Vector2(0.0781, 0.2500)],
]

static var _all: Dictionary[String, Look] = {}

var key := "PLAIN"
var order := 0
var title := "Мандрівник"
var eye := Vector2.ZERO
var metal := Vector2.ZERO
var weapon := Vector2.ZERO
var portrait: String:
	get: return "portrait_" + key.to_lower()
var figure: String:
	get: return "alanec_hero" if key == "PLAIN" else "dress_" + key.to_lower()


static func all() -> Array[Look]:
	if _all.is_empty():
		for i in TABLE.size():
			var l := Look.new()
			l.order = i
			l.key = TABLE[i][0]
			l.eye = TABLE[i][1]
			l.metal = TABLE[i][2]
			l.weapon = TABLE[i][3]
			if i >= 1:
				l.title = Item.SETS[i - 1] if i <= 5 else GearCatalog.THEMES[i - 6] if i <= 18 else GearCatalog.UNIVERSAL_NAMES[i - 19]
			_all[l.key] = l
	return _all.values()


static func named(k: String) -> Look:
	all()
	return _all.get(k)


static func of(i: Item) -> Look:
	match i.family:
		GearCatalog.LEGACY:
			return all()[1 + i.tier]
		GearCatalog.UNIVERSAL:
			return all()[18 + i.variant]
	return all()[4 + i.family]


## Скільки справних одягнених речей має кожен образ, за порядком слотів.
static func count(items: Array[Item]) -> Dictionary[Look, int]:
	var out: Dictionary[Look, int] = {}
	for i in Gear.dressed(items):
		if not i.broken:
			out[of(i)] = out.get(of(i), 0) + 1
	return out


## За нічиєї 4 + 4 перемагає комплект зі зброєю.
static func active(items: Array[Item]) -> Look:
	var best: Look = null
	var n := 0
	var found := count(items)
	for l in found:
		if found[l] > n:
			best = l
			n = found[l]
	return best if n >= NEED else all()[0]


## Усі моделі каталогу, що належать образу.
func models() -> PackedInt32Array:
	var out := PackedInt32Array()
	for v in GearCatalog.MAX_VARIANT + 1:
		for t in 5:
			var i := Item.make(0, 0, t, 100, v)
			if of(i) == self:
				for s in 8:
					out.append(v * 40 + t * 8 + s)
	return out

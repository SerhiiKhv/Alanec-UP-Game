class_name Bonuses
extends RefCounted
## Що дає одягнене спорядження. На реальний XP розвитку речі не впливають.

const SET_GOLD := [.02, .03, .04, .05, .06]
const SEVENTH := ["7 шт.: щотижня додатковий матеріал", "7 шт.: матеріали й уламок за випробування тижня",
	"7 шт.: матеріали й уламок за 5 ідеальних днів", "7 шт.: ідеальний день дає +50% золота дня",
	"7 шт.: +10% бойового XP і щотижня артефакт і матеріали"]

## Атака, захист, мана, удача.
var stats: Array[float] = [0.0, 0.0, 0.0, 0.0]
var battle_xp := 0.0
var boss_xp := 0.0
var gold := 0.0
var luck := 0.0
var double_day := 0.0
var discount := 0.0
var care := 0.0
## Сьомий рівень класичних комплектів, за рідкістю.
var seventh: Array[bool] = [false, false, false, false, false]
var lines: PackedStringArray = []


func battle_xp_bonus(boss: bool) -> float:
	return clampf(battle_xp + (boss_xp if boss else 0.0), 0, .3)


static func of(items: Array[Item], streak: int) -> Bonuses:
	var b := Bonuses.new()
	var on: Array[Item] = []
	for i in items:
		if i.worn and not i.broken:
			on.append(i)
			b.stats[i.main_stat] += i.main
			b.stats[i.second_stat] += i.second
	b._universal(on)
	b.gold = b.stats[3] * .005
	b.luck = b.stats[3] * .0025
	b._passives(on, streak)
	b._classic(on)
	b._classes(on)
	b.gold = minf(.4, b.gold)
	b.luck = minf(.2, b.luck)
	b.double_day = minf(.5, b.double_day)
	b.discount = minf(.15, b.discount)
	b.care = minf(.9, b.care)
	return b


func _universal(on: Array[Item]) -> void:
	var sets := {}
	var slots := {}
	for i in on:
		if i.family == GearCatalog.UNIVERSAL and not slots.has(i.slot):
			slots[i.slot] = true
			sets.get_or_add(i.variant, []).append(i)
	for v: int in sets:
		var bonus := GearCatalog.universal_bonus(v, sets[v].size())
		for i: Item in sets[v]:
			stats[i.main_stat] += i.main * bonus
			stats[i.second_stat] += i.second * bonus
		lines.append("Комплект «%s» %d/8 · %s" % [GearCatalog.UNIVERSAL_NAMES[v - 1], sets[v].size(),
			"+%s до характеристик його речей" % Say.percent(bonus) if bonus > 0 else "бонус із 3 предметів"])


func _passives(on: Array[Item], streak: int) -> void:
	for i in on:
		if i.tier < 2:
			continue
		var need: int = [0, 3, 7][i.tier - 2]
		if streak < need:
			lines.append("Пасив «%s» спить: потрібна серія %d+ дн." % [Item.PASSIVES[i.slot], need])
			continue
		var v: float = Item.PASSIVE_VALUES[i.slot][i.tier - 2]
		match i.slot:
			0:
				boss_xp += v
			1:
				gold += v
			2, 7:
				care += v
			3:
				double_day += v
			4:
				discount += v
			5:
				luck += v
			_:
				battle_xp += minf(Item.FLAME_CAP[i.tier - 2], v * streak)
		lines.append("%s: %s" % [Item.PASSIVES[i.slot], i.passive_body()])


func _classic(on: Array[Item]) -> void:
	var count := [0, 0, 0, 0, 0]
	for i in on:
		if i.family == GearCatalog.LEGACY:
			count[i.tier] += 1
	for t in 5:
		if count[t] == 0:
			continue
		var parts := PackedStringArray()
		if count[t] >= 3:
			gold += SET_GOLD[t]
			luck += .05 if t == 3 else 0.0
			parts.append("3 шт.: +%s золота%s" % [Say.percent(SET_GOLD[t]), " і +5% удачі" if t == 3 else ""])
		if count[t] >= 5:
			battle_xp += SET_GOLD[t]
			parts.append("5 шт.: +%s бойового XP" % Say.percent(SET_GOLD[t]))
		if count[t] >= 7:
			seventh[t] = true
			battle_xp += .1 if t == 4 else 0.0
			parts.append(SEVENTH[t])
		lines.append("Сет «%s» %d/8%s" % [Item.SETS[t], count[t], "" if parts.is_empty() else ": " + "; ".join(parts)])


func _classes(on: Array[Item]) -> void:
	var sets := {}
	for i in on:
		if i.family >= 2:
			sets.get_or_add(i.family, []).append(i)
	for f: int in sets:
		var slots := {}
		for i: Item in sets[f]:
			slots[i.slot] = true
		var bonus := GearCatalog.set_bonus(slots.size())
		var names := PackedStringArray()
		for s: int in GearCatalog.FOCUS[f - 2]:
			names.append(GearCatalog.STAT_NAMES[s].to_lower())
			var points := 0.0
			for i: Item in sets[f]:
				points += (i.main if i.main_stat == s else 0.0) + (i.second if i.second_stat == s else 0.0)
			stats[s] += points * bonus
		lines.append("Комплект «%s» %d/8 · %s" % [GearCatalog.THEMES[f - 2], slots.size(),
			"+%s до %s цього комплекту" % [Say.percent(bonus), " / ".join(names)] if bonus > 0 else "бонус із 3 предметів"])

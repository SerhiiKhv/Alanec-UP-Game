class_name Loot
extends RefCounted
## Здобич: матеріали, уламки, можливо річ.

const MATERIALS := ["FANG", "PLATE", "ESSENCE"]

var materials := {}
var shards := 0
var item: Item


static func eligible_tier(level: int) -> int:
	var t := 0
	for i in 5:
		if Item.MIN_LEVEL[i] <= level:
			t = i
	return t


static func every(count: int) -> Dictionary:
	return {"FANG": count, "PLATE": count, "ESSENCE": count}


static func merge(bag: Dictionary, more: Dictionary) -> void:
	for k: String in more:
		bag[k] = clampi(bag.get(k, 0) + more[k], 0, 0x7fffffff)


static func from_role(role: String) -> String:
	return "FANG" if role in ["ASSASSIN", "BERSERK", "EMBER"] else "PLATE" if role in ["TANK", "GRUNT"] else "ESSENCE"


static func for_slot(slot: int) -> String:
	return "FANG" if slot in [0, 3] else "ESSENCE" if slot in [5, 6] else "PLATE"


static func roll_variant(r: JavaRandom, focus: int, families: Array) -> int:
	if GearCatalog.universal_focus(focus):
		return focus - GearCatalog.FOCUS_BASE
	if focus != GearCatalog.ANY and (focus == 0 or focus == 1 or families.has(focus)):
		return GearCatalog.variant_for(focus, r.next_int(10 if focus == 1 else 3))
	var draw := r.next_int(100)
	if draw < 15:
		return 0
	if draw < 50 or families.is_empty():
		return GearCatalog.variant_for(1, r.next_int(10))
	return GearCatalog.variant_for(r.pick(families), r.next_int(3))


static func artifact(g: Gear, level: int, grade: int, r: JavaRandom, focus: int, families: Array) -> Item:
	var cap := eligible_tier(level)
	var tier: int = [clampi(cap - 1, 0, 1), mini(cap, 2), mini(cap, 3), cap, cap][grade]
	var quality := 85 + clampi(grade, 0, 4) * 6 + r.next_int(12)
	var slot := r.next_int(8)
	return Item.make(g.next_id, slot, tier, quality, roll_variant(r, focus, families))


## Винагорода за реальні справи; складність зафіксована разом зі списком завдань.
static func work(g: Gear, level: int, grade: int, r: JavaRandom, focus: int, families: Array, difficulty: int) -> Loot:
	var out := Loot.new()
	var effort := clampi(difficulty, 0, 2) - 1
	if grade >= 2 or r.next_float() < (.35 if grade == 1 else .10):
		out.item = artifact(g, level, grade, r, focus, families)
	out.materials = {MATERIALS[r.next_int(3)]: 1} if grade == 0 else every(grade)
	if effort > 0:
		merge(out.materials, {MATERIALS[r.next_int(3)]: 1})
	out.shards = [0, 1, 3, 6, 12][grade]
	if out.item:
		out.item.quality = clampi(out.item.quality + 4 * effort, 80, 120)
	return out


func apply(g: Gear) -> void:
	g.shards = clampi(g.shards + shards, 0, 0x7fffffff)
	if item:
		g.next_id += 1
		g.items.append(item)


func summary() -> String:
	var out := PackedStringArray()
	for m: Dictionary in War.table().materials:
		if materials.get(m.key, 0) > 0:
			out.append("%s +%d" % [m.title, materials[m.key]])
	if shards > 0:
		out.append("Уламки +%d" % shards)
	if item:
		out.append("%s · %s · %d%%" % [item.title(), Item.TIERS[item.tier], item.quality])
	return " · ".join(out)

class_name Market
## Лоти крамниць. Ключ лота позначає одну річ у торговця на день або тиждень.

const FORGE := 0
const ARCANA := 1
const ARMORY := 2
const JEWELER := 3
const ARMOR := [1, 2, 3, 4, 7]
const MAGICAL := [3, 4, 5, 12, 19, 22]


static func shape(variant: int, slot: int) -> int:
	if GearCatalog.family(variant) == GearCatalog.LEGACY:
		return -1
	return GearCatalog.WEAPON_ART.find(GearCatalog.art(variant, 0).trim_prefix("gear_art_")) if slot == 0 else GearCatalog.shape(variant)


static func stock(day: int, week: int, daily: Array, weekly: Array) -> Array[Dictionary]:
	var out: Array[Dictionary] = []
	var used := {}
	for v in 4:
		var r := JavaRandom.new(903071 * week + v * 311)
		var slot: int = 0 if v <= ARCANA else r.pick(ARMOR) if v == ARMORY else 5 + r.next_int(2)
		out.append(_pick("mw%d_%d" % [week, v], v, slot, 3 if v == posmod(week, 4) else 2, weekly, r, used))
	for v in 4:
		var r := JavaRandom.new(574837 * day + v * 2473)
		var armor := ARMOR.duplicate()
		if v == ARMORY:
			r.shuffle(armor)
		else:
			armor = r.shuffle(armor.slice(0, 4)) + [7]
		for i in 4:
			var slot: int = 0 if v == FORGE else (0 if i % 2 == 0 else 6) if v == ARCANA else armor[i] if v == ARMORY else 5 + i % 2
			out.append(_pick("md%d_%d_%d" % [day, v, i], v, slot, 0 if i < 2 else 1, daily, r, used))
	return out


static func _pick(key: String, vendor: int, slot: int, tier: int, open: Array, r: JavaRandom, used: Dictionary) -> Dictionary:
	var pool := []
	for v in GearCatalog.MAX_VARIANT + 1:
		var f := GearCatalog.family(v)
		var s := shape(v, slot)
		if (f >= 2 and not open.has(f)) or (slot == 0 and MAGICAL.has(s) != (vendor == ARCANA)) or used.has("%d/%d" % [slot, s]):
			continue
		if slot == 0 and tier == 0 and vendor == ARCANA and s != 3 and s != 4:
			continue
		pool.append(v)
	var variant: int = r.pick(pool)
	used["%d/%d" % [slot, shape(variant, slot)]] = true
	return offer(key, tier, slot, Item.PRICE[tier], variant, vendor)


static func offer(key: String, tier: int, slot: int, price: int, variant: int, vendor: int) -> Dictionary:
	return {"key": key, "tier": tier, "slot": slot, "price": price, "level": Item.MIN_LEVEL[tier], "variant": variant, "vendor": vendor}


static func current(key: String, day: int, week: int) -> bool:
	return key.begins_with("md%d_" % day) or key.begins_with("mw%d_" % week)


static func price(o: Dictionary, discount: float) -> int:
	return Say.round_up(o.price * (1 - discount))


## Троє пропозицій мандрівного торговця, поки триває його подія.
static func caravan(slot_: int, level: int) -> Array[Dictionary]:
	var out: Array[Dictionary] = []
	var t := Loot.eligible_tier(level)
	var r := JavaRandom.new(slot_ * 17047)
	for s: int in [0, 2, 6]:
		out.append(offer("caravan_%d_%d" % [slot_, s], t, s, Item.PRICE[t] * 4 / 5, GearCatalog.variant_for(GearCatalog.UNIVERSAL, r.next_int(10)), 4))
	return out

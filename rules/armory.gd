class_name Armory
extends RefCounted
## Каталог знайдених моделей, захищені й нові речі, збережені набори, закріплений образ.

enum Order { POWER, NEW, SLOT, SET, QUALITY }
const ORDER_NAMES := ["Рідкість", "Нові", "Тип", "Комплект", "Якість"]

var catalog: Dictionary[int, bool] = {}
var locks: Dictionary[int, bool] = {}
var fresh: Dictionary[int, bool] = {}
## Номер набору 0..4 -> [назва, номери речей].
var kits: Dictionary[int, Array] = {}
var skin: Look = null
var order := Order.POWER
var next_id := 1
var helmet := false
var effects := true


static func decode(text: String, gear: Gear) -> Armory:
	var a := Armory.new()
	var p := text.split("|")
	if p.size() < 8 or p[0] != "1":
		a.scan(gear, true)
		return a
	for s in p[2].split(",", false):
		a.catalog[s.to_int()] = true
	for s in p[3].split(",", false):
		a.locks[s.to_int()] = true
	for s in p[4].split(",", false):
		a.fresh[s.to_int()] = true
	for s in p[5].split(";", false):
		var q := s.split(":")
		if q.size() == 3:
			a.kits[q[0].to_int()] = [Marshalls.base64_to_utf8(q[1]), Array(q[2].split(",", false)).map(func(x: String) -> int: return x.to_int())]
	a.skin = Look.named(p[6]) if p[6] else null
	a.order = maxi(0, Order.keys().find(p[7])) as Order
	a.next_id = p[1].to_int()
	if p.size() >= 10:
		a.helmet = p[8] == "1"
		a.effects = p[9] != "0"
	a.scan(gear, true)
	return a


static func _list(ids: Array) -> String:
	ids.sort()
	return ",".join(ids.map(str))


func encode() -> String:
	var saved := PackedStringArray()
	var numbers := kits.keys()
	numbers.sort()
	for k: int in numbers:
		saved.append("%d:%s:%s" % [k, Marshalls.utf8_to_base64(kits[k][0]), _list(kits[k][1].duplicate())])
	var s := "|".join(PackedStringArray(["1", str(next_id), _list(catalog.keys()), _list(locks.keys()), _list(fresh.keys()),
		";".join(saved), skin.key if skin else "", Order.keys()[order]]))
	return s if not helmet and effects else s + "|%d|%d" % [int(helmet), int(effects)]


## Знайдене лишається в каталозі назавжди; позначки зниклих речей прибираються.
func scan(gear: Gear, quiet := false) -> void:
	var ids := {}
	for i in gear.items:
		ids[i.id] = true
		catalog[i.model] = true
		if not quiet and i.id >= next_id:
			fresh[i.id] = true
	for set_: Dictionary in [locks, fresh]:
		for id: int in set_.keys():
			if not ids.has(id):
				set_.erase(id)
	next_id = gear.next_id


func collected(look: Look) -> int:
	var slots := {}
	for m in look.models():
		if catalog.has(m):
			slots[m % 8] = true
	return slots.size()


func display(items: Array[Item]) -> Look:
	return skin if skin and collected(skin) == 8 else Look.active(items)


func in_kit(id: int) -> bool:
	return kits.values().any(func(k: Array) -> bool: return k[1].has(id))


func protected(id: int) -> bool:
	return locks.has(id) or in_kit(id)


func sorted(items: Array[Item]) -> Array[Item]:
	var out := items.duplicate()
	out.sort_custom(func(a: Item, b: Item) -> bool: return _before(_rank(a), _rank(b)))
	return out


func _rank(i: Item) -> Array:
	var power := [-i.tier, -i.upgrade, -i.quality, i.id]
	match order:
		Order.NEW:
			return [int(not fresh.has(i.id)), -i.id]
		Order.SLOT:
			return [i.slot] + power
		Order.SET:
			return [Look.of(i).title, i.slot] + power
		Order.QUALITY:
			return [-i.quality] + power
	return power


static func _before(a: Array, b: Array) -> bool:
	for k in a.size():
		if a[k] != b[k]:
			return a[k] < b[k]
	return false

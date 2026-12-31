class_name Gear
extends RefCounted
## Гаманець, сумка й одяг. Дії змінюють стан лише тоді, коли повертають порожній рядок.

var gold := 0
var shards := 0
var next_id := 1
var chests: Array[int] = [0, 0, 0, 0, 0]
var pity: Array[int] = [0, 0, 0]
var quest_mark := 0
var level_mark := 0
var rank_mark := 0
var week_perfect := 0
## Тиждень ідеальної скрині, тиждень скрині боса, день щоденної, ключ серії.
var marks: Array[String] = ["", "", "", ""]
var bought: Array[String] = []
var buy_week := ""
var buy_count := 0
var ready := false
var items: Array[Item] = []


static func decode(text: String) -> Gear:
	var g := Gear.new()
	var p := text.split("|")
	if p.size() < 20:
		return g
	for k in [0, 1, 2, 4, 5, 6, 7, 8, 9, 10, 17]:
		if not p[k].is_valid_int():
			return g
	g.gold = p[0].to_int()
	g.shards = p[1].to_int()
	g.next_id = p[2].to_int()
	var c := p[3].split(",")
	if c.size() == 5:
		for k in 5:
			g.chests[k] = c[k].to_int()
	for k in 3:
		g.pity[k] = p[4 + k].to_int()
	g.quest_mark = p[7].to_int()
	g.level_mark = p[8].to_int()
	g.rank_mark = p[9].to_int()
	g.week_perfect = p[10].to_int()
	for k in 4:
		g.marks[k] = p[11 + k]
	for s in p[15].split(",", false):
		g.bought.append(s)
	g.buy_week = p[16]
	g.buy_count = p[17].to_int()
	g.ready = p[18] == "1"
	for s in p[19].split(";", false):
		var i := Item.decode(s)
		if i:
			g.items.append(i)
	return g


func encode() -> String:
	var things := PackedStringArray()
	for i in items:
		things.append(i.encode())
	return "|".join(PackedStringArray([str(gold), str(shards), str(next_id), ",".join(chests.map(str)),
		str(pity[0]), str(pity[1]), str(pity[2]), str(quest_mark), str(level_mark), str(rank_mark), str(week_perfect),
		marks[0], marks[1], marks[2], marks[3], ",".join(bought), buy_week, str(buy_count), "1" if ready else "0", ";".join(things)]))


func find(id: int) -> Item:
	for i in items:
		if i.id == id:
			return i
	return null


## Одягнені речі за порядком слотів, у кожному слоті одна.
func worn() -> Array[Item]:
	return dressed(items)


static func dressed(all: Array[Item]) -> Array[Item]:
	var out: Array[Item] = []
	for s in Item.SLOTS.size():
		for i in all:
			if i.worn and i.slot == s:
				out.append(i)
				break
	return out


func sell(id: int) -> String:
	var i := find(id)
	if i == null:
		return "Предмет не знайдено"
	if i.worn:
		return "Спершу зніміть предмет"
	if i.tier >= 4:
		return "Міфічні предмети не продаються"
	gold += i.sell_price()
	items.erase(i)
	return ""


func dismantle(id: int) -> String:
	var i := find(id)
	if i == null:
		return "Предмет не знайдено"
	if i.worn:
		return "Спершу зніміть предмет"
	shards += Item.SHARDS[i.tier]
	items.erase(i)
	return ""


func equip(id: int, level: int) -> String:
	var i := find(id)
	if i == null:
		return "Предмет не знайдено"
	if level < Item.MIN_LEVEL[i.tier]:
		return "Потрібен %d-й рівень" % Item.MIN_LEVEL[i.tier]
	for x in items:
		if x.slot == i.slot:
			x.worn = false
	i.worn = true
	return ""


func unequip(id: int) -> String:
	var i := find(id)
	if i:
		i.worn = false
	return ""


func repair(id: int) -> String:
	var i := find(id)
	if i == null:
		return "Предмет не знайдено"
	var cost := i.repair_price()
	if cost <= 0:
		return "Ремонт не потрібен"
	if gold < cost:
		return "Недостатньо золота"
	gold -= cost
	i.wear = 100
	return ""


func upgrade(id: int) -> String:
	var i := find(id)
	if i == null:
		return "Предмет не знайдено"
	var cost := i.upgrade_price()
	if cost == Vector2i.ZERO:
		return "Максимальне покращення"
	if gold < cost.x:
		return "Недостатньо золота"
	if shards < cost.y:
		return "Недостатньо уламків"
	gold -= cost.x
	shards -= cost.y
	i.upgrade += 1
	return ""


## Знос за день. status: 2 ідеальний день, 1 частковий, 0 нічого; gap: повністю пропущені дні.
func apply_day(status: int, gap: int, saved: float) -> void:
	var idle := Say.round_up(12 * (1.0 - saved))
	var delta := 5 if status == 2 else -Say.round_up(2 * (1.0 - saved)) if status == 1 else -idle
	delta -= gap * idle
	for i in items:
		if i.worn and i.tier >= 1:
			i.wear = clampi(i.wear + delta, 0, 100)

class_name Growth
## Рівні: справжній розвиток (лише за реальні справи) та окремий бойовий досвід.

const RANK_LEVELS := [16, 25, 45, 70, 100]
const RANKS := ["D", "C", "B", "A", "S"]


class Life:
	extends RefCounted
	var xp := 0
	var exam := -1
	var raw_level := 1
	var level := 1
	var need := 100
	var inside := 0
	var rank := "E"
	## 0, коли вищого рангу немає.
	var next_rank_level := 0
	var exam_ready := false
	var exam_target := ""


class Fight:
	extends RefCounted
	var xp := 0
	var level := 1
	var need := 80
	var inside := 0


static func life_xp(level: int) -> int:
	var n := maxi(level, 1) - 1
	return 97 * n + 3 * n * (n + 1) / 2


static func fight_xp(level: int) -> int:
	return 80 * (level - 1) + 10 * (level - 1) * (level - 2)


static func _level(xp: int, cost: Callable, top: int) -> int:
	var low := 1
	var high := top
	while low < high:
		var mid := (low + high + 1) / 2
		if cost.call(mid) <= xp:
			low = mid
		else:
			high = mid - 1
	return low


static func life(xp: int, exam: int) -> Life:
	var p := Life.new()
	p.xp = xp
	p.exam = exam
	p.raw_level = _level(xp, life_xp, 65536)
	var waiting := exam >= 0 and exam < RANKS.size()
	p.level = mini(p.raw_level, RANK_LEVELS[exam] - 1) if waiting else p.raw_level
	p.need = 97 + 3 * p.level
	p.inside = p.need if p.level < p.raw_level else maxi(0, xp - life_xp(p.level))
	for i in RANKS.size():
		if p.level >= RANK_LEVELS[i]:
			p.rank = RANKS[i]
		elif p.next_rank_level == 0:
			p.next_rank_level = RANK_LEVELS[i]
	p.exam_ready = waiting and p.raw_level >= RANK_LEVELS[exam]
	p.exam_target = RANKS[exam] if waiting else ""
	return p


static func fight(xp: int) -> Fight:
	var p := Fight.new()
	p.xp = xp
	p.level = _level(xp, fight_xp, 20000)
	p.need = 80 + 20 * (p.level - 1)
	p.inside = maxi(0, xp - fight_xp(p.level))
	return p


## Звання героя за найсильнішими рисами.
static func title(strength: int, endurance: int, intellect: int, discipline: int, streak: int) -> String:
	var peak := maxi(maxi(strength, endurance), maxi(intellect, discipline))
	if peak <= 0:
		return "Новачок"
	var line := (peak * 9 + 9) / 10
	var s := strength >= line
	var e := endurance >= line
	var i := intellect >= line
	var d := discipline >= line
	var k := 1 if streak >= 7 else 0
	if int(s) + int(e) + int(i) + int(d) >= 3:
		return ["Універсал", "Майстер рівноваги"][k]
	if s and e:
		return ["Атлет", "Незламний атлет"][k]
	if s and i:
		return ["Воїн-учень", "Воїн-мудрець"][k]
	if e and i:
		return ["Дослідник", "Невтомний дослідник"][k]
	if d and s:
		return ["Вартовий", "Лицар залізної волі"][k]
	if d and e:
		return ["Мандрівник", "Незламний мандрівник"][k]
	if d and i:
		return ["Старанний учень", "Мудрець"][k]
	if s:
		return ["Воїн", "Сталевий воїн"][k]
	if e:
		return ["Слідопит", "Невтомний слідопит"][k]
	if i:
		return ["Шукач знань", "Хранитель знань"][k]
	return ["Хранитель порядку", "Майстер дисципліни"][k]

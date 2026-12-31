extends Node
## Стан героя. Єдине місце, яке читає й записує збереження; екрани лише питають і просять зміни.

signal changed
signal said(text: String)
## Нагорода: що додалося, {xp, gold, shards, will, from, to}.
signal earned(gain: Dictionary)
## Подія з назвою та текстом, іноді з річчю.
signal noted(title: String, text: String, item: Item)
## Рядки [назва, пояснення, малюнок, колір]: нові рівні, навички, комплекти.
signal grew(news: Array)
signal weather_changed

const KEEP := 6
const SIX_HOURS := 6 * 3600

## Тека збережень; перевірки підставляють свою, щоб не чіпати справжній прогрес.
var folder := "user://"
var fields := {}
var gear := Gear.new()
var armory := Armory.new()
var days := Days.new()
var world := World.new()
var milestones := Milestones.new()
var life := Growth.life(0, 0)
var fight := Growth.fight(0)
var air := Climate.now()
## Що показати гравцеві на першому екрані.
var warning := ""
## Збережень ще не було: варто запропонувати файл старої версії.
var newborn := false

var _bonuses: Bonuses


## Для перевірок: стала мить і сталий випадок.
var fixed_ms := 0
var dice := 0


func now_ms() -> int:
	return fixed_ms if fixed_ms else int(Time.get_unix_time_from_system() * 1000)


func zone() -> int:
	return 0 if fixed_ms else int(Time.get_time_zone_from_system().bias) * 60


## Сьогоднішній місцевий день.
func today() -> int:
	return floori((now_ms() / 1000 + zone()) / 86400.0)


func midnight(day: int) -> int:
	return (day * 86400 - zone()) * 1000


func sense() -> void:
	air = Climate.at(now_ms(), zone())


func random() -> JavaRandom:
	return JavaRandom.new(dice if dice else randi() << 16 ^ Time.get_ticks_usec())


func _ready() -> void:
	add_child(days)
	add_child(world)
	start()
	days.roll()
	var timer := Timer.new()
	timer.wait_time = 10
	timer.timeout.connect(func() -> void:
		sense()
		if fields.day != Dates.text(today()):
			days.roll()
		else:
			world.refresh()
		weather_changed.emit())
	add_child(timer)
	timer.start()


func start() -> void:
	DirAccess.make_dir_recursive_absolute(folder + "history")
	newborn = not _open(folder + "progress.sav") and not _recover()
	if newborn:
		var f := ProgressFile.decode(FileAccess.get_file_as_string("res://game/new_hero.txt"))
		for k: String in ["day", "week", "todayKeys", "marketDaily", "marketWeekly", "battleWorldV1", "lifeV1", "armoryV1"]:
			f[k] = ""
		_apply(f)


# ---------------------------------------------------------------- що видно

var hero_name: String:
	get: return fields.playerName if fields.playerName else "Мисливець"
var title: String:
	get: return Tasks.table().prizes[days.life.path.badge].title if days.life.path.badge >= 0 else Growth.title(fields.cStr, fields.cEnd, fields.cInt, fields.cDisc, fields.streak)
var look: Look:
	get: return armory.display(gear.items)
var bonuses: Bonuses:
	get:
		if _bonuses == null:
			_bonuses = Bonuses.of(gear.items, fields.streak)
		return _bonuses


# ---------------------------------------------------------------- що змінює гравець

func equip(id: int) -> bool:
	return _try(gear.equip(id, life.level), "armor")


func unequip(id: int) -> bool:
	return _try(gear.unequip(id), "armor")


func repair(id: int) -> bool:
	return _try(gear.repair(id), "coin")


func upgrade(id: int) -> bool:
	return _try(gear.upgrade(id), "coin")


func sell(id: int) -> bool:
	if armory.protected(id):
		return _try("Річ захищено", "")
	return _try(gear.sell(id), "coin")


func dismantle(id: int) -> bool:
	if armory.protected(id):
		return _try("Річ захищено", "")
	return _try(gear.dismantle(id), "coin")


func lock(id: int, on: bool) -> void:
	if on:
		armory.locks[id] = true
	else:
		armory.locks.erase(id)
	keep()


func seen(id: int) -> void:
	if armory.fresh.erase(id):
		keep()


func sort_by(order: Armory.Order) -> void:
	armory.order = order
	keep()


func pin_look(l: Look) -> void:
	armory.skin = l
	keep()


func rename(text: String) -> void:
	fields.playerName = text.strip_edges().replace("\n", "").replace("\t", "").left(20)
	keep()


func _try(error: String, sound: String) -> bool:
	if error:
		said.emit(error)
		return false
	Sound.play(sound)
	keep()
	return true


# ---------------------------------------------------------------- збереження

func keep() -> void:
	forget_bonuses()
	var found := Realm.discover(world.w, world.hero())
	if found:
		note("Відкрито новий шлях: " + ", ".join(found), "Відкриття")
	armory.scan(gear)
	fields.gear = gear.encode()
	fields.armoryV1 = armory.encode()
	fields.battleWorldV1 = Wire.write(world.w)
	days.store(fields)
	save()
	var news := milestones.news()
	if news:
		grew.emit(news)
	changed.emit()


func forget_bonuses() -> void:
	_bonuses = null


## Рівні за поточним досвідом.
func relevel() -> void:
	life = Growth.life(fields.xp, fields.examIdx)
	fight = Growth.fight(fields.combatXp)


func say(text: String) -> void:
	said.emit(text)


func note(text: String, title_ := "", item: Item = null) -> void:
	noted.emit(title_, text, item)


func balance() -> Array:
	return [fields.xp, gear.gold, gear.shards, Realm.will_balance(world.w), life.level]


## Показує, що додалося від миті start.
func receipt(start: Array) -> void:
	var now := balance()
	var gain := {"xp": maxi(0, now[0] - start[0]), "gold": maxi(0, now[1] - start[1]), "shards": maxi(0, now[2] - start[2]), "will": maxi(0, now[3] - start[3]), "from": start[4], "to": now[4]}
	if gain.xp + gain.gold + gain.shards + gain.will > 0 or gain.to > gain.from:
		Sound.play("reward" if gain.to > gain.from else "quest")
		earned.emit(gain)


const NUMBERS := ["combatXp", "prevBest", "streak", "bestStreak", "questsDone", "physDone", "engDone", "perfectDays", "bossWins", "wkXp", "wkGold", "wkQuests"]
const DEFAULTS := {"dayLevel": 1, "weekLevel": 1, "gearFocus": -1, "examIdx": -1, "diff": 1, "dayDiff": 1, "weekDiff": 1, "customSeq": 1, "remMMin": 540, "remEMin": 1200,
	"penalty": false, "reportPending": false, "remMOn": true, "remEOn": true, "remBossOn": true, "remWOn": true}
const TEXTS := ["lastFull", "todayKeys", "hist", "bossDone", "marketDaily", "marketWeekly", "grants", "bossGrants", "examDay", "examDone", "disabled", "customs", "lastReport", "journal"]


## Поля, яких не було в давніх збереженнях, отримують початкові значення.
func _apply(f: Dictionary) -> void:
	fields = f
	for k: String in NUMBERS:
		f.get_or_add(k, 0)
	for k: String in TEXTS:
		f.get_or_add(k, "")
	f.merge(DEFAULTS)
	gear = Gear.decode(f.gear)
	armory = Armory.decode(f.get("armoryV1", ""), gear)
	world.w = Realm.read(f.get("battleWorldV1", ""))
	days.load_from(f)
	relevel()
	forget_bonuses()
	milestones.forget()


func _open(path: String) -> bool:
	if not FileAccess.file_exists(path):
		return false
	var f := ProgressFile.decode(FileAccess.get_file_as_string(path))
	if f.is_empty():
		return false
	_apply(f)
	return true


func copies() -> PackedStringArray:
	var out := PackedStringArray()
	for f in DirAccess.get_files_at(folder + "history"):
		if f.ends_with(".sav"):
			out.append((folder + "history").path_join(f))
	out.sort()
	out.reverse()
	return out


func _recover() -> bool:
	for path in copies():
		if _open(path):
			warning = "Пошкоджене збереження відновлено з локальної копії."
			return true
	return false


## Спершу поруч, потім заміна: обірваний запис не псує попередній файл.
static func _write(path: String, text: String) -> bool:
	var f := FileAccess.open(path + ".tmp", FileAccess.WRITE)
	if f == null:
		return false
	f.store_string(text)
	f.flush()
	var fine := f.get_error() == OK
	f.close()
	return fine and DirAccess.rename_absolute(path + ".tmp", path) == OK


func save() -> void:
	var text := ProgressFile.encode(fields)
	if not _write(folder + "progress.sav", text):
		warning = "Не вдалося записати прогрес. Перевір вільне місце."
		said.emit(warning)
		return
	var last := copies()
	if last.is_empty() or Time.get_unix_time_from_system() - FileAccess.get_modified_time(last[0]) > SIX_HOURS:
		_copy(text)


func _copy(text: String) -> bool:
	var fine := _write((folder + "history").path_join("%013d.sav" % int(Time.get_unix_time_from_system() * 1000)), text)
	var all := copies()
	for i in range(KEEP, all.size()):
		DirAccess.remove_absolute(all[i])
	return fine


func export_text() -> String:
	return ProgressFile.encode(fields)


## Поточний прогрес спершу лягає в локальну копію.
func import_text(text: String) -> bool:
	var f := ProgressFile.decode(text)
	if f.is_empty() or not _copy(ProgressFile.encode(fields)):
		return false
	_apply(f)
	newborn = false
	save()
	days.roll()
	return true


func dismantle_many(ids: Array) -> void:
	for id: int in ids:
		if not armory.protected(id):
			gear.dismantle(id)
	Sound.play("coin")
	keep()


func save_kit(k: int) -> void:
	var ids := gear.worn().map(func(i: Item) -> int: return i.id)
	if ids.is_empty():
		return
	armory.kits[k] = [armory.kits[k][0] if armory.kits.has(k) else "Набір %d" % (k + 1), ids]
	keep()


func wear_kit(k: int) -> bool:
	if world.w.fight:
		return _try("Зміни набір після бою", "")
	var target: Array[Item] = []
	for i in gear.items:
		if armory.kits[k][1].has(i.id):
			target.append(i)
	if target.size() != armory.kits[k][1].size():
		return _try("Бракує речей. Збережи набір знову.", "")
	for i in target:
		if i.broken:
			return _try("Спершу полагодь зламані речі набору", "")
		if life.level < Item.MIN_LEVEL[i.tier]:
			return _try("Потрібен рівень %d" % Item.MIN_LEVEL[i.tier], "")
	for i in gear.items:
		i.worn = i in target
	return _try("", "armor")


func set_effects(on: bool) -> void:
	armory.effects = on
	keep()

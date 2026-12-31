extends Node
## Стан героя. Єдине місце, яке читає й записує збереження; екрани лише питають і просять зміни.

signal changed
signal said(text: String)
signal weather_changed

const KEEP := 6
const SIX_HOURS := 6 * 3600

## Тека збережень; перевірки підставляють свою, щоб не чіпати справжній прогрес.
var folder := "user://"
var fields := {}
var gear := Gear.new()
var armory := Armory.new()
var life := Growth.life(0, 0)
var fight := Growth.fight(0)
var air := Climate.now()
## Що показати гравцеві на першому екрані.
var warning := ""
## Збережень ще не було: варто запропонувати файл старої версії.
var newborn := false

var _bonuses: Bonuses


func _ready() -> void:
	start()
	var timer := Timer.new()
	timer.wait_time = 10
	timer.timeout.connect(func() -> void:
		air = Climate.now()
		weather_changed.emit())
	add_child(timer)
	timer.start()


func start() -> void:
	DirAccess.make_dir_recursive_absolute(folder + "history")
	newborn = not _open(folder + "progress.sav") and not _recover()
	if newborn:
		var f := ProgressFile.decode(FileAccess.get_file_as_string("res://game/new_hero.txt"))
		f.day = Time.get_date_string_from_system()
		f.todayKeys = ""
		_apply(f)


# ---------------------------------------------------------------- що видно

var hero_name: String:
	get: return fields.playerName if fields.playerName else "Мисливець"
var title: String:
	get: return Growth.title(fields.cStr, fields.cEnd, fields.cInt, fields.cDisc, fields.streak)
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
	_keep()


func seen(id: int) -> void:
	if armory.fresh.erase(id):
		_keep()


func sort_by(order: Armory.Order) -> void:
	armory.order = order
	_keep()


func pin_look(l: Look) -> void:
	armory.skin = l
	_keep()


func rename(text: String) -> void:
	fields.playerName = text.strip_edges().replace("\n", "").replace("\t", "").left(20)
	_keep()


func _try(error: String, sound: String) -> bool:
	if error:
		said.emit(error)
		return false
	Sound.play(sound)
	_keep()
	return true


# ---------------------------------------------------------------- збереження

func _keep() -> void:
	armory.scan(gear)
	fields.gear = gear.encode()
	fields.armoryV1 = armory.encode()
	_bonuses = null
	save()
	changed.emit()


func _apply(f: Dictionary) -> void:
	fields = f
	for k: String in ["streak", "bestStreak", "questsDone", "perfectDays", "bossWins", "combatXp"]:
		fields.get_or_add(k, 0)
	gear = Gear.decode(f.gear)
	armory = Armory.decode(f.get("armoryV1", ""), gear)
	life = Growth.life(f.xp, f.get("examIdx", -1))
	fight = Growth.fight(f.combatXp)
	_bonuses = null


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
	changed.emit()
	return true


func dismantle_many(ids: Array) -> void:
	for id: int in ids:
		if not armory.protected(id):
			gear.dismantle(id)
	Sound.play("coin")
	_keep()


func save_kit(k: int) -> void:
	var ids := gear.worn().map(func(i: Item) -> int: return i.id)
	if ids.is_empty():
		return
	armory.kits[k] = [armory.kits[k][0] if armory.kits.has(k) else "Набір %d" % (k + 1), ids]
	_keep()


func wear_kit(k: int) -> bool:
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
	_keep()

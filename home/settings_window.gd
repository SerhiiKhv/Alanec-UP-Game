class_name SettingsWindow
extends GameWindow
## Ім'я, квести, складність, копії прогресу, звук.

const TABS := [["Профіль", "gem_hero"], ["Квести", "gem_scroll"], ["Складність", "gem_swords"], ["Звук", "gem_sound"], ["Копії даних", "gem_bag"]]
const COPIES := 4
const LEVELS := [["Легкий", "Обсяг квестів ×0,75, XP і золото ×0,8. Рівні зростають повільніше."], ["Звичайний", "Базовий обсяг квестів і нагород."],
	["Важкий", "Обсяг квестів ×1,3, XP і золото ×1,2. Рівні зростають швидше."]]

var _page := VBoxContainer.new()
var _buttons: Array[Button] = []
var _status := Ui.text("", 21, Tone.GOLD)


func _init(tab := 0) -> void:
	super("Налаштування")
	dress(Kind.DIALOG)
	var side := Ui.column([], 8)
	side.size_flags_stretch_ratio = .36
	for i in TABS.size():
		var b := Ui.button(TABS[i][0], show_tab.bind(i), TABS[i][1], &"Tab")
		b.toggle_mode = true
		b.alignment = HORIZONTAL_ALIGNMENT_LEFT
		b.custom_minimum_size.y = 64
		_buttons.append(b)
		side.add_child(b)
	_page.add_theme_constant_override("separation", 12)
	body.add_child(Ui.row([side, Ui.scroll(_page)], 18))
	show_tab(tab)


func show_tab(i: int) -> void:
	for k in _buttons.size():
		_buttons[k].set_pressed_no_signal(k == i)
	if _status.get_parent():
		_status.get_parent().remove_child(_status)
	Ui.clear(_page)
	_page.add_child(Ui.heading(TABS[i][1], TABS[i][0]))
	_page.add_child(_status)
	_say("")
	[_profile, _quests, _difficulty, _sound, _copies][i].call()


func _say(words: String) -> void:
	_status.text = words
	_status.visible = words != ""


func _copies() -> void:
	_page.add_child(Ui.button("Завантажити прогрес із файлу", _pick, "gem_book"))
	_page.add_child(Ui.text("У старій версії: Налаштування, Копії даних, «Зберегти прогрес у файл». Тут вибери цей файл.", 20, Tone.DIM))
	_page.add_child(Ui.button("Зберегти прогрес у файл", _export, "gem_scroll"))
	_page.add_child(Ui.text("Файл однаковий для обох версій, тож його можна повернути й у стару.", 20, Tone.DIM))
	_page.add_child(Ui.heading("gem_clock", "Локальні копії"))
	var all := Game.copies()
	if all.is_empty():
		_page.add_child(Ui.text("Перша копія з'явиться після зміни прогресу.", 20, Tone.DIM))
	for path in all:
		var f := ProgressFile.decode(FileAccess.get_file_as_string(path))
		if f.is_empty():
			continue
		var t := Time.get_datetime_dict_from_unix_time(path.get_file().get_basename().to_int() / 1000 + int(Time.get_time_zone_from_system().bias) * 60)
		var words := "%02d.%02d.%d, %02d:%02d · рівень %d · %d зол." % [t.day, t.month, t.year, t.hour, t.minute, Growth.life(f.xp, f.get("examIdx", -1)).level, Gear.decode(f.gear).gold]
		_page.add_child(Ui.row([Ui.label(words, 20), Ui.button("Повернути", _confirm.bind(FileAccess.get_file_as_string(path)), "", &"Tab")]))


func _pick() -> void:
	_dialog("", DisplayServer.FILE_DIALOG_MODE_OPEN_FILE, func(path: String) -> void:
		var text := FileAccess.get_file_as_string(path) if _size(path) <= ProgressFile.MAX_BYTES else ""
		if ProgressFile.decode(text).is_empty():
			_say("Файл неповний, пошкоджений або не від цієї гри.")
		else:
			_confirm(text))


static func _size(path: String) -> int:
	var f := FileAccess.open(path, FileAccess.READ)
	return f.get_length() if f else 0


func _confirm(text: String) -> void:
	var f := ProgressFile.decode(text)
	var who := "%s, рівень %d, %d зол., речей: %d." % [f.playerName if f.playerName else "Мисливець", Growth.life(f.xp, f.get("examIdx", -1)).level, Gear.decode(f.gear).gold, Gear.decode(f.gear).items.size()]
	GameWindow.ask(get_parent(), "Замінити прогрес?", who + "\nПоточний прогрес перед заміною збережеться як локальна копія.", "Замінити", func() -> void:
		var fine: bool = Game.import_text(text)
		show_tab(COPIES)
		_say("Прогрес завантажено" if fine else "Не вдалося завантажити прогрес"))


func _export() -> void:
	_dialog("alanec_life_up_progress.txt", DisplayServer.FILE_DIALOG_MODE_SAVE_FILE, func(path: String) -> void:
		var f := FileAccess.open(path, FileAccess.WRITE)
		var fine := f != null and f.store_string(Game.export_text())
		if f:
			f.close()
		_say("Прогрес збережено у файл" if fine else "Не вдалося зберегти файл"))


func _dialog(name_: String, mode: DisplayServer.FileDialogMode, then: Callable) -> void:
	if not DisplayServer.has_feature(DisplayServer.FEATURE_NATIVE_DIALOG_FILE):
		_say("Ця система не дає вибрати файл.")
		return
	var done := func(ok: bool, paths: PackedStringArray, _filter: int) -> void:
		if ok and not paths.is_empty():
			then.call_deferred(paths[0])
	var filters := PackedStringArray(["*.txt,*.sav;Прогрес Alanec;text/plain"]) if name_ else PackedStringArray()
	if DisplayServer.file_dialog_show("Файл прогресу", "", name_, false, mode, filters, done) != OK:
		_say("Не вдалося відкрити вибір файлу.")


func _profile() -> void:
	var field := LineEdit.new()
	field.text = Game.fields.playerName
	field.placeholder_text = "Мисливець"
	field.max_length = 20
	field.custom_minimum_size.y = 58
	field.size_flags_horizontal = SIZE_EXPAND_FILL
	var keep := Ui.button("Зберегти", func() -> void:
		Game.rename(field.text)
		field.release_focus()
		_say("Ім'я збережено"))
	_page.add_child(Ui.label("Ім'я героя", 21, Tone.GOLD, false))
	_page.add_child(Ui.row([field, keep]))
	_page.add_child(Ui.row([Ui.text("Відблиски обладунків і зброї", 21), Switch.new(Game.armory.effects, func(on: bool) -> void: Game.set_effects(on))]))


func _quests() -> void:
	_page.add_child(Ui.button("Мої квести", func() -> void: Screens.open(CustomsWindow.new()), "gem_scroll"))
	_page.add_child(Ui.button("Обрати вправи", func() -> void: Screens.open(ExercisesWindow.new()), "gem_body"))
	_page.add_child(Ui.text("Нагадувань на телефон у цій версії ще немає.", 20, Tone.DIM))


func _difficulty() -> void:
	var now: int = Game.fields.diff
	var line := Ui.row([], 8)
	for i in LEVELS.size():
		var b := Ui.button(LEVELS[i][0], func() -> void:
			Game.days.set_difficulty(i)
			show_tab(2), "", &"Tab")
		b.toggle_mode = true
		b.set_pressed_no_signal(i == now)
		line.add_child(Ui.wide(b))
	_page.add_child(line)
	_page.add_child(Ui.text(LEVELS[now][1], 22))
	_page.add_child(Ui.text("Зміна діє одразу, якщо сьогодні ще нічого не виконано, інакше з наступного дня.", 20, Tone.DIM))


func _sound() -> void:
	for bus: String in Sound.BUSES:
		var words := Ui.label("%s: %d%%" % [Sound.BUSES[bus][0], Sound.level(bus)], 21)
		var s := HSlider.new()
		s.max_value = 100
		s.value = Sound.level(bus)
		s.custom_minimum_size.y = 44
		s.value_changed.connect(func(v: float) -> void:
			Sound.set_level(bus, int(v), false)
			words.text = "%s: %d%%" % [Sound.BUSES[bus][0], int(v)])
		s.drag_ended.connect(func(_moved: bool) -> void:
			Sound.set_level(bus, int(s.value), true)
			if bus == "UI":
				Sound.play("coin"))
		_page.add_child(Ui.column([words, s], 2))

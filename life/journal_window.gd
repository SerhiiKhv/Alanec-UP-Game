class_name JournalWindow
extends LiveWindow
## Журнал тіла: заміри, графік, фото. Фото лишаються тільки на цьому телефоні.

const NAMES := ["Вага, кг", "Талія, см", "Груди, см", "Стегна, см", "Біцепс, см"]

var _metric := 0
var _now := ["", "", "", "", ""]


func _init() -> void:
	super("Журнал тіла")
	dress(Kind.PAGE)
	for j: Array in Game.days.journal:
		if j[0] == Game.fields.day:
			_now = j.slice(1, 6)


static func photo_path(day: String) -> String:
	return "user://photos/%s.jpg" % day


static func number(text: String) -> String:
	var t := text.strip_edges().replace(",", ".")
	return t if t.is_valid_float() and t.to_float() > 0 and t.to_float() < 500 else ""


func build() -> Control:
	var d := Game.days
	var boxes := []
	for i in 5:
		boxes.append(Ui.column([Ui.label(NAMES[i], 18, Tone.DIM), Ui.field(_now[i], "", 6, 2, func(t: String) -> void: _now[i] = t)], 2))
	var left := [Ui.heading("gem_body", "Запис за сьогодні"), Ui.grid(2, boxes), Ui.row([Ui.wide(Ui.button("Зберегти", _save, "gem_check")), Ui.wide(Ui.button("Додати фото", _photo, "gem_eye", &"Tab"))]),
		Ui.text("Фото зберігаються лише на цьому телефоні й не входять у файл прогресу.", 17, Tone.DIM)]
	var points := []
	for j: Array in d.journal:
		if j[_metric + 1]:
			points.append([_shown(j[0]).left(5), j[_metric + 1].to_float()])
	var right := [Ui.chips(NAMES, _metric, func(i: int) -> void:
		_metric = i
		redraw()), Ui.panel(Chart.of(points)), Ui.heading("gem_scroll", "Записи")]
	if d.journal.is_empty():
		right.append(Ui.text("Записів ще немає.", 20, Tone.DIM))
	var all := d.journal.duplicate()
	all.reverse()
	for j: Array in all:
		var parts := []
		for i in 5:
			if j[i + 1]:
				parts.append("%s %s" % [NAMES[i].get_slice(",", 0), Say.tenth(j[i + 1].to_float())])
		var kids: Array = [Ui.column([Ui.label(_shown(j[0]), 21, Tone.GOLD, false), Ui.text(", ".join(parts) if parts else "Лише фото", 19)], 0),
			Ui.button("Видалити", func() -> void:
				GameWindow.ask(get_parent(), "Видалити запис?", _shown(j[0]), "Видалити", func() -> void:
					DirAccess.remove_absolute(photo_path(j[0]))
					d.drop_measure(j[0])), "", &"Quiet")]
		if j[6] == "1" and FileAccess.file_exists(photo_path(j[0])):
			var picture := TextureButton.new()
			picture.texture_normal = ImageTexture.create_from_image(Image.load_from_file(photo_path(j[0])))
			picture.ignore_texture_size = true
			picture.stretch_mode = TextureButton.STRETCH_KEEP_ASPECT_COVERED
			picture.custom_minimum_size = Vector2(90, 90)
			picture.mouse_filter = MOUSE_FILTER_PASS
			picture.pressed.connect(_big.bind(j[0], picture.texture_normal))
			kids.push_front(picture)
		right.append(Ui.panel(Ui.row(kids, 12)))
	return panes(left, right, .8)


static func _shown(day: String) -> String:
	return Dates.shown(Dates.day(day))


func _save() -> void:
	var values := _now.map(number)
	if values.all(func(v: String) -> bool: return v == ""):
		Screens.say("Введи хоча б одне значення")
		return
	Game.days.save_measure(Game.fields.day, values)
	Screens.say("Запис збережено")


func _photo() -> void:
	if not DisplayServer.has_feature(DisplayServer.FEATURE_NATIVE_DIALOG_FILE):
		Screens.say("Ця система не дає вибрати файл.")
		return
	DisplayServer.file_dialog_show("Фото", "", "", false, DisplayServer.FILE_DIALOG_MODE_OPEN_FILE, ["*.jpg,*.jpeg,*.png,*.webp;Фото;image/jpeg,image/png,image/webp"],
		func(ok: bool, paths: PackedStringArray, _f: int) -> void:
			if ok and paths:
				_take.call_deferred(paths[0]))


func _take(path: String) -> void:
	var image := Image.new()
	var data := FileAccess.get_file_as_bytes(path)
	if image.load_jpg_from_buffer(data) != OK and image.load_png_from_buffer(data) != OK and image.load_webp_from_buffer(data) != OK:
		Screens.say("Не вдалося прочитати фото")
		return
	var s := 1024.0 / maxi(image.get_width(), image.get_height())
	if s < 1:
		image.resize(int(image.get_width() * s), int(image.get_height() * s), Image.INTERPOLATE_LANCZOS)
	DirAccess.make_dir_recursive_absolute("user://photos")
	image.save_jpg(photo_path(Game.fields.day), .85)
	Game.days.mark_photo(Game.fields.day)
	Screens.say("Фото додано")


func _big(day: String, picture: Texture2D) -> void:
	var w := GameWindow.new(_shown(day), 900)
	var t := TextureRect.new()
	t.texture = picture
	t.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	t.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	t.size_flags_vertical = SIZE_EXPAND_FILL
	w.body.add_child(Ui.column([t]))
	open(w)

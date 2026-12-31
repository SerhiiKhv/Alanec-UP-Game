extends "res://studio/bench.gd"
## Майстерня місць. Запускається з редактора кнопкою «Місця» і править data/places.json.

const Canvas := preload("res://studio/canvas.gd")
const HOURS := [["Ранок", 8.0], ["День", 13.0], ["Вечір", 19.0], ["Ніч", 23.0]]
const ARENAS := {"cinema_coliseum": "Колізей", "cinema_bridge": "Перший міст", "cinema_wood": "Ліс", "cinema_cave": "Печера", "cinema_mire": "Болото", "cinema_ruins": "Руїни", "cinema_keep": "Цитадель", "cinema_tower": "Вежа",
	"cinema_ice": "Крижаний перевал", "cinema_ash": "Попеляста кузня", "cinema_forge": "Забута кузня", "cinema_tide": "Підземна ріка", "cinema_veil": "Стежка тіней", "cinema_vault": "Сховище відлунь"}
const FOLDERS := ["wide", "plaza", "guild", "atlas", "trail", "rift", "arena", "cinema"]
const HELP := "Вибери місце внизу.\nЗолоті рамки: таблички гри. Кружечки: живі деталі. Тягни їх мишкою.\nЩоб додати нове, натисни кнопку праворуч унизу й перетягни на місце.\nКоліщатко наближає, права кнопка пересуває вид.\nDelete прибирає деталь. Ctrl+Z, Ctrl+S.\nСвоя картина: поклади файл у теку art, наприклад art/plaza/plaza_nova.webp, вона з'явиться у списку «Картина»."

var place: Scenery
## Куди зберігати; перевірка пише в окремий файл.
var path := Places.PATH
var now := 0

var _view := SubViewport.new()
var _canvas := Canvas.new()
var _list := ItemList.new()
var _all := []
var _air := Climate.now()
var _undo: Array[String] = []
var _redo: Array[String] = []
var _dirty := false


## Порожнє місце: лише картина, як на арені.
class Picture:
	extends Scenery


func _ready() -> void:
	Game.folder = "user://studio/"
	DirAccess.make_dir_recursive_absolute("user://studio/history")
	Game.start()
	Game.newborn = false
	Screens.hush = true
	_frame("Місця")
	_screen(_view)
	_canvas.view = _view
	_canvas.clip_contents = true
	_place(_canvas, Rect2(12, 64, 1204, 556))
	_canvas.picked.connect(choose)
	_canvas.lifted.connect(remember)
	_canvas.dragged.connect(_pull)
	_canvas.zoomed.connect(_zoom)
	_canvas.panned.connect(func(by: Vector2) -> void: _look(Transform2D(0, by) * _view.canvas_transform))
	_air.set_hour(13)
	_air.sky = Climate.Weather.CLEAR
	_air.previous = _air.sky
	_build_top()
	_build_list()
	_build_kinds()
	show_place(0)


func _build_top() -> void:
	var hour := OptionButton.new()
	for q: Array in HOURS:
		hour.add_item(q[0])
	hour.select(1)
	hour.item_selected.connect(func(i: int) -> void:
		_air.set_hour(HOURS[i][1])
		show_place(now))
	var sky := OptionButton.new()
	for q: String in Climate.SKY_NAMES:
		sky.add_item(q)
	sky.item_selected.connect(func(i: int) -> void:
		_air.sky = i as Climate.Weather
		_air.previous = _air.sky)
	var marks := CheckBox.new()
	marks.text = "Рамки"
	marks.button_pressed = true
	marks.toggled.connect(func(on: bool) -> void: _canvas.active = on)
	_tools([hour, sky, marks, _note, _button("Назад", undo), _button("Вперед", redo), _button("Зберегти", save)])
	hour.custom_minimum_size.x = 130
	sky.custom_minimum_size.x = 130


func _build_list() -> void:
	_add("Столиця", func() -> Scenery: return Capital.new())
	for k: String in District.PLACES:
		if k not in ["dark", "palace"]:
			_add(District.PLACES[k][0], func() -> Scenery: return District.new(k))
	_add("Гільдія", func() -> Scenery: return GuildPlace.new())
	for i in 4:
		_add(Shop.STALLS[i][0], func() -> Scenery: return Shop.new(i))
	for h: Dictionary in War.table().homes:
		_add("Маєток: " + h.title, func() -> Scenery:
			Game.world.w.estate.homeTier = h.key
			return HousePlace.new())
	_add("Локації", func() -> Scenery: return Atlas.new())
	_add("Далекі землі", func() -> Scenery: return FarLands.new())
	for r: Dictionary in War.table().regions:
		_add(r.short, func() -> Scenery: return Picture.new(r.title, r.art, true))
	for t: Dictionary in War.table().trails:
		_add(t.title, func() -> Scenery: return Picture.new(t.title, t.art))
	_add("Глибини: Стежка тіней", func() -> Scenery: return Picture.new("Стежка тіней", "rift_crypt"))
	for k: String in ARENAS:
		_add("Арена: " + ARENAS[k], func() -> Scenery: return Picture.new(ARENAS[k], k))
	_list.max_columns = 0
	_list.same_column_width = true
	_list.fixed_column_width = 222
	_list.add_theme_font_size_override("font_size", 16)
	_list.item_selected.connect(show_place)
	_list.focus_mode = FOCUS_NONE
	_place(_list, Rect2(12, 632, 740, 256))


func _add(title: String, make: Callable) -> void:
	_all.append([title, make])
	_list.add_item(title)


func _build_kinds() -> void:
	var box := VBoxContainer.new()
	var l := Label.new()
	l.text = "Додати живу деталь"
	l.add_theme_font_size_override("font_size", 19)
	l.add_theme_color_override("font_color", Tone.GOLD)
	box.add_child(l)
	var flow := HFlowContainer.new()
	for k: String in LivingArt.KINDS:
		var b := _button(LivingArt.KINDS[k][0], add.bind(k))
		b.focus_mode = FOCUS_NONE
		b.add_theme_font_size_override("font_size", 16)
		b.custom_minimum_size = Vector2(104, 40)
		flow.add_child(b)
	box.add_child(flow)
	_place(box, Rect2(766, 632, 450, 256))


# ---------------------------------------------------------------- вибір

func show_place(i: int) -> void:
	now = i
	_list.select(i)
	Game.air = _air
	if place:
		Screens.windows.erase(place)
		_view.remove_child(place)
		place.queue_free()
	place = _all[i][1].call()
	_view.add_child(place)
	place._sheet.visible = false
	place._bar.modulate.a = .35
	_canvas.place = place
	_look(Transform2D.IDENTITY)
	choose("", null)


func choose(kind: String, id: Variant) -> void:
	_canvas.kind = kind
	_canvas.chosen = id
	_fill()


## Запис цього місця; для деталей ключем є картина, яку видно.
func _own(key: String) -> Dictionary:
	if not Places.DATA.has(key):
		Places.DATA[key] = {}
	return Places.DATA[key]


func _live() -> Array:
	var q := _own(place.art_name())
	if not q.has("live"):
		q.live = []
	return q.live


func _spot_of(id: String) -> Dictionary:
	for q in place.placed:
		if q.id == id:
			return q
	return {}


func _own_spot(id: String) -> Dictionary:
	var q := _own(place.place_key)
	if not q.has("spots"):
		q.spots = {}
	if not q.spots.has(id):
		var p := _spot_of(id)
		q.spots[id] = {"x": snappedf(p.x, .001), "y": snappedf(p.y, .001)}
	return q.spots[id]


# ---------------------------------------------------------------- правки

func remember() -> void:
	_undo.append(JSON.stringify(Places.DATA, "", false))
	if _undo.size() > 80:
		_undo.pop_front()
	_redo.clear()


func undo() -> void:
	_swap(_undo, _redo)


func redo() -> void:
	_swap(_redo, _undo)


func _swap(from: Array[String], to: Array[String]) -> void:
	if from.is_empty():
		return
	to.append(JSON.stringify(Places.DATA, "", false))
	Places.DATA = JSON.parse_string(from.pop_back())
	_dirty = true
	show_place(now)


func _pull(by: Vector2) -> void:
	var art := place.on_art(1, 1) - place.on_art(0, 0)
	var q: Dictionary = _live()[_canvas.chosen] if _canvas.kind == "live" else _own_spot(_canvas.chosen)
	q.x = snappedf(clampf(q.x + by.x / art.x, -.05, 1.05), .0001)
	q.y = snappedf(clampf(q.y + by.y / art.y, -.05, 1.05), .0001)
	_touch(true, false)


func _touch(edited := true, panel := true) -> void:
	_dirty = _dirty or edited
	if _canvas.kind != "live":
		place.redraw()
	if panel:
		_fill.call_deferred()


func add(kind: String) -> void:
	remember()
	var at := _canvas.design(_canvas.size / 2)
	var zero := place.on_art(0, 0)
	var art := place.on_art(1, 1) - zero
	_live().append({"kind": kind, "x": snappedf((at.x - zero.x) / art.x, .001), "y": snappedf((at.y - zero.y) / art.y, .001), "size": 1.0})
	choose("live", _live().size() - 1)
	_touch()
	say("Перетягни «%s» на місце" % LivingArt.KINDS[kind][0].to_lower())


func drop() -> void:
	if _canvas.kind != "live":
		return
	remember()
	_live().remove_at(_canvas.chosen)
	choose("", null)
	_dirty = true


func copy() -> void:
	remember()
	var q: Dictionary = _live()[_canvas.chosen].duplicate()
	q.x += .03
	_live().append(q)
	choose("live", _live().size() - 1)
	_touch()


func save() -> void:
	if not _dirty:
		say("Змін немає", Tone.DIM)
		return
	var f := FileAccess.open(path, FileAccess.WRITE)
	if f == null or not f.store_string(Places.text()):
		say("Не вдалося записати файл", Tone.DANGER)
		return
	_dirty = false
	say("Збережено. Запусти гру, місце вже нове")


# ---------------------------------------------------------------- вид

func _zoom(by: float, at: Vector2) -> void:
	var z := _view.canvas_transform.x.x
	var to := clampf(z * by, 1, 5)
	var p := _view.canvas_transform.affine_inverse() * at
	_look(Transform2D(0, Vector2.ONE * to, 0, at - p * to))


func _look(m: Transform2D) -> void:
	var z := m.x.x
	m.origin = m.origin.clamp(Vector2(1300, 600) * (1 - z), Vector2.ZERO)
	_view.canvas_transform = m


func _process(_dt: float) -> void:
	Game.air = _air
	_canvas.queue_redraw()


func _unhandled_key_input(e: InputEvent) -> void:
	var k := e as InputEventKey
	if not k.pressed:
		return
	if k.keycode == KEY_DELETE:
		drop()
	elif k.ctrl_pressed and k.keycode == KEY_Z:
		if k.shift_pressed:
			redo()
		else:
			undo()
	elif k.ctrl_pressed and k.keycode == KEY_S:
		save()


# ---------------------------------------------------------------- поля праворуч

func _fill() -> void:
	_wipe()
	_head(_all[now][0])
	if _canvas.kind == "live" and _canvas.chosen < _live().size():
		_fill_live(_live()[_canvas.chosen])
	elif _canvas.kind == "spot":
		_fill_spot(_canvas.chosen)
	else:
		_pictures()
	_head("Як користуватись")
	_hint(HELP)


func _fill_live(q: Dictionary) -> void:
	_head(LivingArt.KINDS[q.kind][0])
	if q.kind != "weather":
		_number("Розмір", q.get("size", 1.0), .1, 6, .05, func(v: float) -> void: q.size = v)
	_number("Сила", q.get("power", 1.0), 0, 3, .05, func(v: float) -> void: q.power = v)
	var c := ColorPickerButton.new()
	c.color = Color(q.get("tone", LivingArt.KINDS[q.kind][1]))
	c.edit_alpha = false
	c.pressed.connect(remember)
	c.color_changed.connect(func(v: Color) -> void:
		q.tone = v.to_html(false)
		_dirty = true)
	_line_of("Колір", c)
	_choice("Коли", q.get("when", ""), [["", "Завжди"], ["day", "Удень"], ["night", "Уночі"]], func(v: String) -> void:
		if v:
			q.when = v
		else:
			q.erase("when"))
	_side.add_child(_button("Ще одна така", copy))
	_side.add_child(_button("Прибрати", drop))


func _fill_spot(id: String) -> void:
	var q := _spot_of(id)
	if q.is_empty():
		return
	_head("Табличка")
	if q.fixed:
		var field := LineEdit.new()
		field.text = q.words
		field.max_length = 40
		field.text_submitted.connect(func(words: String) -> void:
			remember()
			_own_spot(id).text = words.strip_edges()
			_touch())
		field.focus_exited.connect(func() -> void:
			if field.text != q.words:
				field.text_submitted.emit(field.text))
		_side.add_child(field)
	else:
		_hint("Напис тут міняється сам під час гри." if q.words else "Це дрібниця, яку можна роздивитися. Напису вона не має.")
	if Places.spot(place.place_key, id):
		_side.add_child(_button("Повернути, як було", func() -> void:
			remember()
			_own(place.place_key).spots.erase(id)
			_touch()))


func _pictures() -> void:
	var names := []
	for f: String in FOLDERS:
		for file in ResourceLoader.list_directory("res://art/" + f):
			var n := file.get_basename()
			if file.get_extension() in ["webp", "png", "jpg"] and not names.has(n):
				names.append(n)
	names.sort()
	var list := [["", "Як було"]]
	for n: String in names:
		list.append([n, n])
	_choice("Картина", _own(place.place_key).get("art", ""), list, func(v: String) -> void:
		if v:
			_own(place.place_key).art = v
		else:
			_own(place.place_key).erase("art")
		show_place.call_deferred(now))

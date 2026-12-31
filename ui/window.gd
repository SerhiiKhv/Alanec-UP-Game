class_name GameWindow
extends Control
## Вікно гри. Вигляд задає kind:
## PAGE сторінка на весь екран із «‹ Назад» угорі, DIALOG картка над сценою, SHEET фіолетовий аркуш,
## READING темна сторінка для читання, ROOM картка праворуч у кімнаті, ALERT коротке запитання чи повідомлення.

signal closed

enum Kind { DIALOG, PAGE, SHEET, READING, ALERT, ROOM }

const VEILS := {Kind.DIALOG: .627, Kind.SHEET: .728, Kind.READING: .66, Kind.ALERT: .6}
const CARDS := {Kind.DIALOG: &"Board", Kind.SHEET: &"Sheet", Kind.READING: &"Page", Kind.ALERT: &"Alert"}

## Аргументи, з якими вікно відкриється знову після бою; null — не відкривати.
var again: Variant = null
var kind := Kind.DIALOG
## Розділ бічної панелі: 0 герой, 1 квести, 2 локації, 3 місто, 4 ачівки, -1 той самий, що й під вікном.
var tab := -1
## Малюнок кімнати позаду картки, для Kind.ROOM.
var room := ""
## Напис кнопки «назад» на сторінці.
var back_word := "‹ Назад"
## Сторінка на весь екран, без бічної панелі.
var full := false
## Сторінка без власного заголовка: розділ бічної панелі.
var bare := false
## Найбільша ширина картки або сторінки; 0 — скільки є.
var wide := 0.0
var high := 0.0

var body := MarginContainer.new()

var _center := CenterContainer.new()
var _card: Container
var _title: Label
var _caption := ""
var _closing := false


func _init(title: String, width := 1143.0, height := 0.0) -> void:
	set_anchors_preset(PRESET_FULL_RECT)
	texture_filter = TEXTURE_FILTER_LINEAR_WITH_MIPMAPS
	_caption = title
	wide = width
	high = height
	body.size_flags_vertical = SIZE_EXPAND_FILL
	body.size_flags_horizontal = SIZE_EXPAND_FILL


## Обрати вигляд. Викликати одразу після super().
func dress(as_: Kind, width := 0.0) -> void:
	kind = as_
	wide = width
	high = 0
	if as_ == Kind.PAGE:
		mouse_filter = MOUSE_FILTER_IGNORE


func _enter_tree() -> void:
	if _card == null:
		_frame()


func _frame() -> void:
	_title = Ui.glow(_caption, 18)
	_title.size_flags_horizontal = SIZE_EXPAND_FILL
	_title.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	if kind == Kind.PAGE:
		_frame_page()
		return
	if kind == Kind.ROOM:
		_frame_room()
		return
	var veil := ColorRect.new()
	veil.color = Color(Tone.NIGHT, VEILS[kind])
	veil.set_anchors_preset(PRESET_FULL_RECT)
	add_child(veil)
	_center.set_anchors_preset(PRESET_FULL_RECT)
	_center.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_center)
	_card = PanelContainer.new()
	_card.theme_type_variation = CARDS[kind]
	_center.add_child(_card)
	var kids: Array = []
	var shut := Ui.button("Закрити  ×", close, "", &"Quiet")
	shut.custom_minimum_size.y = Ui.dp(44)
	match kind:
		Kind.DIALOG:
			var line := TextureRect.new()
			line.texture = Ui.fade3(Tone.OLD_GOLD)
			line.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
			line.custom_minimum_size.y = 1.5
			kids = [Ui.row([_title, shut]), line, body]
		Kind.SHEET:
			kids = [Ui.row([_title, shut]), body]
		Kind.READING:
			_title.add_theme_font_size_override("font_size", Ui.sp(19))
			shut.add_theme_color_override("font_color", Tone.IVORY)
			var line := ColorRect.new()
			line.color = Color(Tone.OLD_GOLD, .4)
			line.custom_minimum_size.y = 1.5
			kids = [Ui.row([_title, shut]), line, body]
		Kind.ALERT:
			_title.visible = _caption != ""
			kids = [_title, body]
	_card.add_child(Ui.column(kids, 24 if kind == Kind.ALERT else 6))
	resized.connect(_measure)
	_measure()


func _frame_page() -> void:
	var m := MarginContainer.new()
	m.set_anchors_preset(PRESET_FULL_RECT)
	m.mouse_filter = MOUSE_FILTER_IGNORE
	for side: String in ["left", "right"]:
		m.add_theme_constant_override("margin_" + side, int(Ui.dp(10)))
	m.add_theme_constant_override("margin_bottom", 4)
	add_child(m)
	var kids: Array = []
	if not bare:
		var hero := back_word == "Герой"
		var back := Ui.button(back_word, close, "gem_back" if hero else "", &"Quiet")
		back.custom_minimum_size.y = Ui.dp(44)
		if hero:
			back.add_theme_constant_override("icon_max_width", int(Ui.dp(19)))
		_title.visible = _caption != ""
		kids.append(Ui.row([back, _title] + head(), 18))
	kids.append(body)
	_card = Ui.column(kids, 2)
	if wide > 0:
		_center.set_anchors_preset(PRESET_FULL_RECT)
		_center.mouse_filter = MOUSE_FILTER_IGNORE
		m.add_child(_center)
		_center.add_child(_card)
		resized.connect(_measure)
		_measure()
	else:
		m.add_child(_card)


## Кімната: картина на весь екран, назва-вихід ліворуч угорі, картка праворуч.
func _frame_room() -> void:
	var back := Ui.picture(room, 0)
	back.set_anchors_preset(PRESET_FULL_RECT)
	back.mouse_filter = MOUSE_FILTER_STOP
	add_child(back)
	var shade := TextureRect.new()
	shade.texture = Scenery._dusk()
	shade.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	shade.set_anchors_preset(PRESET_FULL_RECT)
	shade.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(shade)
	var exit := Ui.marker("‹  " + _caption, close)
	exit.position = Vector2(Ui.dp(9), Ui.dp(5))
	add_child(exit)
	_card = Ui.panel(body)
	_card.set_anchors_preset(PRESET_FULL_RECT)
	_card.anchor_left = .38
	_card.offset_left = 0
	_card.offset_top = Ui.dp(50)
	_card.offset_right = -Ui.dp(10)
	_card.offset_bottom = -Ui.dp(9)
	add_child(_card)


## Що показати вгорі сторінки праворуч від назви.
func head() -> Array:
	return []


func _measure() -> void:
	var gap := Vector2(Ui.dp(15), Ui.dp(8)) if kind == Kind.DIALOG else Vector2(Ui.dp(9), Ui.dp(9))
	var room := (size if size.x > 0 else Vector2(1300, 600)) - gap * 2
	if kind == Kind.PAGE:
		_card.custom_minimum_size = Vector2(minf(wide, room.x), size.y - 6)
		return
	var w := minf(wide if wide > 0 else {Kind.DIALOG: Ui.dp(748), Kind.SHEET: Ui.dp(650), Kind.READING: Ui.dp(540), Kind.ALERT: Ui.dp(400)}[kind], room.x)
	var h := high if high > 0 else 0.0 if kind in [Kind.ALERT, Kind.READING] else room.y
	_card.custom_minimum_size = Vector2(w, minf(h, room.y))


func _ready() -> void:
	Screens.windows.append(self)
	if kind in [Kind.PAGE, Kind.ROOM]:
		arrive()
		return
	_card.modulate.a = .25
	await get_tree().process_frame
	_card.pivot_offset = _card.size / 2
	_card.scale = Vector2.ONE * .954
	var t := create_tween().set_parallel().set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	t.tween_property(_card, "modulate:a", 1, .2)
	t.tween_property(_card, "scale", Vector2.ONE, .205)


## Сторінка з'являється коротким зсувом збоку.
func arrive() -> void:
	modulate.a = .38
	position.x = Ui.dp(10)
	var t := create_tween().set_parallel().set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	t.tween_property(self, "modulate:a", 1, .185)
	t.tween_property(self, "position:x", 0, .185)


## Клавіатура телефону не закриває поле, у яке пишуть.
func _process(dt: float) -> void:
	var box := get_viewport().gui_get_focus_owner()
	var rise := 0.0
	var keys := DisplayServer.virtual_keyboard_get_height() if DisplayServer.has_feature(DisplayServer.FEATURE_VIRTUAL_KEYBOARD) else 0
	if keys > 0 and box and is_ancestor_of(box) and (box is LineEdit or box is TextEdit):
		var open := get_viewport_rect().size.y * (1.0 - float(keys) / DisplayServer.window_get_size().y)
		rise = maxf(0, box.get_global_rect().end.y - _card.position.y + 12 - open)
	if kind == Kind.ROOM:
		return
	var moving: Control = _center if _center.is_inside_tree() else _card
	if moving:
		moving.position.y = move_toward(moving.position.y, -rise, dt * 1800)


func rename(title: String) -> void:
	_caption = title
	if _title:
		_title.text = title


func close() -> void:
	if _closing:
		return
	_closing = true
	Screens.windows.erase(self)
	closed.emit()
	if kind == Kind.PAGE:
		queue_free()
		return
	var t := create_tween()
	t.tween_property(self, "modulate:a", 0, .13)
	t.tween_callback(queue_free)


func _exit_tree() -> void:
	Screens.windows.erase(self)


## Коротке запитання з двома відповідями. danger: відповідь, після якої щось втрачається.
static func ask(host: Node, title: String, words: String, yes: String, action: Callable, danger := false, no := "Скасувати") -> GameWindow:
	var w := GameWindow.new(title)
	w.dress(Kind.ALERT)
	var go := Ui.fight(yes, func() -> void:
		w.close()
		action.call(), Tone.WINE if danger else Tone.CORE)
	w.body.add_child(Ui.column([Ui.text(words, 21), Ui.answers([Ui.fight(no, w.close) if danger else Ui.button(no, w.close, "", &"Quiet"), go])], 30))
	host.add_child(w)
	return w


## Коротке пояснення з однією кнопкою.
static func tell(host: Node, title: String, words: String) -> void:
	var w := GameWindow.new(title)
	w.dress(Kind.ALERT)
	w.body.add_child(Ui.column([Ui.text(words, 21), Ui.answers([Ui.button("Гаразд", w.close, "", &"Quiet")])], 24))
	host.add_child(w)

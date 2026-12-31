@tool
class_name PlaceSign
extends TextureButton
## Табличка на картині. Посунь її мишкою, напис зміни в полі Words, вигляд обери в Look. Рядки з «%s» гра доповнює сама.
## Якщо заповнити Story, табличка сама показує цю розповідь збільшеною картинкою.

## Табличка: темна дощечка в приміщенні. Назва й Значок: столиця. Крамниця: значок із назвою під ним.
## Лупа: розповідь про річ. Мапа: назва локації з маяками. Невидима: лише місце для дотику.
@export_enum("Табличка", "Назва", "Значок", "Крамниця", "Лупа", "Мапа", "Невидима") var look := 0:
	set(v):
		look = v
		_fit()
@export var words := "":
	set(v):
		words = v
		_fit()
@export var icon: Texture2D:
	set(v):
		icon = v
		_fit()
@export var tone := Color("ffe0a0"):
	set(v):
		tone = v
		queue_redraw()
@export var title := ""
@export_multiline var story := ""

## [малюнок, колір] маячків над назвою на мапі. У столиці перший маячок — крапка «тут щось готове».
var marks := []:
	set(v):
		marks = v
		# Малюнки тримаємо тут: намальоване в _draw має жити, доки табличку видно.
		_art = v.map(func(m: Array) -> Texture2D: return Ui.tex(m[0]) if m[0] else null)
		_fit()
## Число поруч із назвою на мапі.
var count := 0:
	set(v):
		count = v
		_fit()
## Показувати назву над значком.
var named := false:
	set(v):
		if v != named:
			named = v
			queue_redraw()
var action := Callable()

var _art := []
var _t := 0.0
var _own := ""
var _color := Color.WHITE
var _pic: Texture2D
var _home := Vector2.INF
static var _plates := {}


func _ready() -> void:
	_own = words
	_color = tone
	_pic = icon
	_home = _anchor()
	_fit()
	if not Engine.is_editor_hint():
		pressed.connect(func() -> void:
			if action.is_valid():
				action.call())


## Точка картини, яку табличка тримає: середина, а на мапі середина нижнього краю.
func _anchor() -> Vector2:
	return position + size * (Vector2(.5, 1) if look == 5 else Vector2(.5, .5))


func _fit() -> void:
	tooltip_text = words if words else title
	if not is_inside_tree() or look == 6:
		return
	var at := _anchor()
	_resize(at)
	update_minimum_size()
	queue_redraw()


func _resize(at: Vector2) -> void:
	size = _get_minimum_size()
	pivot_offset = size * (Vector2(.5, 1) if look == 5 else Vector2(.5, .5))
	position = at - pivot_offset


func reset() -> void:
	action = Callable()
	marks = []
	count = 0
	words = _own
	tone = _color
	icon = _pic
	visible = story != ""


## Дає табличці справу й показує її. "" лишає напис зі сцени.
func use(what: Callable, color := Color.TRANSPARENT, marks_: Array = [], words_ := "") -> void:
	action = what
	marks = marks_
	if color.a > 0:
		tone = color
	if words_:
		words = _own % words_ if "%s" in _own else words_
	visible = true


## Не дає табличці вийти за край екрана.
func tuck(box: Rect2) -> void:
	if look == 6:
		return
	var at := _home
	if look in [0, 5]:
		var half := size * scale / 2
		var low := 0.0 if look == 5 else half.y
		at = at.clamp(box.position + Vector2(half.x, half.y * 2 - low), box.end - Vector2(half.x, low))
	_resize(at)


func _has_point(p: Vector2) -> bool:
	return Rect2(Vector2.ZERO, size).grow_individual(0 if size.x > 73 else (73 - size.x) / 2, 0 if size.y > 73 else (73 - size.y) / 2, 0 if size.x > 73 else (73 - size.x) / 2, 0 if size.y > 73 else (73 - size.y) / 2).has_point(p)


func _font() -> Font:
	return get_theme_font(&"font", &"Label") if look in [0, 5] else get_theme_font(&"font", &"Strong")


func _wide(text: String, n: int) -> float:
	return _font().get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, n).x


func _get_minimum_size() -> Vector2:
	match look:
		0:
			return Vector2(_wide(words, 21) + 31 + (42 if icon else 0), 58)
		1:
			return Vector2(_wide(words, 18) + 25, 38)
		2:
			return Vector2(50, 50)
		3:
			return Vector2(maxf(67, _wide(words, 17) + 19), 107)
		4:
			return Vector2(31, 31)
		5:
			var w := _wide(words, 20) + 25 + (_wide(str(count), 20) + 14 if count else 0.0)
			return Vector2(maxf(w, marks.size() * 72), 37 + (72 if marks else 0))
	return size


func _process(dt: float) -> void:
	_t += dt
	if marks and look == 5:
		queue_redraw()


static func _plate(id: String, fill: Color, r: float) -> JewelBox:
	if not _plates.has(id):
		var p := JewelBox.new()
		p.fill = PackedColorArray([fill])
		p.edge_width = 1.5
		p.radius = r
		_plates[id] = p
	return _plates[id]


func _label(box: Rect2, text: String, n: int, rim: Color) -> void:
	var p := _plate("city%d" % n, Color(Tone.TWILIGHT, .969), 14 if n > 17 else 9)
	p.edge = PackedColorArray([rim])
	p.draw(get_canvas_item(), box)
	draw_string(_font(), Vector2(box.position.x, box.get_center().y + n * .36), text, HORIZONTAL_ALIGNMENT_CENTER, box.size.x, n, Color.WHITE)


func _coin(c: Vector2, r: float, rim: Color) -> void:
	draw_circle(c, r, Tone.TWILIGHT, true, -1, true)
	draw_texture_rect(Ui.halo(), Rect2(c - Vector2.ONE * r, Vector2.ONE * r * 2), false, Tone.MULBERRY)
	draw_arc(c, r, 0, TAU, 48, rim, 1.5, true)
	if icon:
		var i := r - 7.6
		draw_texture_rect(icon, Rect2(c - Vector2.ONE * i, Vector2.ONE * i * 2), false)


func _dot(at: Vector2) -> void:
	if marks:
		draw_circle(at, 7.6, marks[0][1], true, -1, true)
		draw_arc(at, 7.6, 0, TAU, 24, Tone.TWILIGHT, 1.5, true)


func _draw() -> void:
	var c := size / 2
	var ink := Color.WHITE if is_pressed() else tone
	match look:
		0:
			var p := _plate("wood", Color(Tone.NIGHT, .933), 17)
			p.edge = PackedColorArray([Tone.GOLD, Tone.OLD_GOLD, Tone.BRONZE, Tone.GOLD])
			p.draw(get_canvas_item(), Rect2(Vector2.ZERO, size))
			if icon:
				draw_texture_rect(icon, Rect2(15, c.y - 17, 34, 34), false)
			draw_string(_font(), Vector2(57 if icon else 15, c.y + 7), words, HORIZONTAL_ALIGNMENT_LEFT, -1, 21, ink)
		1:
			_label(Rect2(Vector2.ZERO, size), words, 18, ink)
			_dot(Vector2(size.x - 4, 0))
		2:
			_coin(c, 25, ink)
			_dot(c + Vector2(21, -21))
			if named:
				var w := _wide(words, 17) + 19
				_label(Rect2(c.x - w / 2, c.y - 66, w, 32), words, 17, ink)
		3:
			_coin(Vector2(c.x, 34), 33.6, ink)
			_label(Rect2(0, size.y - 32, size.x, 32), words, 17, ink)
		4:
			draw_circle(c, 15.3, Color(Color("241036"), .863), true, -1, true)
			draw_arc(c, 15.3, 0, TAU, 32, Tone.OLD_GOLD, 1.5, true)
			var g := c - Vector2(1.6, 1.6)
			draw_arc(g, 7.8, 0, TAU, 24, Tone.IVORY, 2.4, true)
			draw_line(g + Vector2(5.6, 5.6), g + Vector2(11.5, 11.5), Tone.GOLD, 3, true)
		5:
			var top := size.y - 37
			for i in marks.size():
				var m := Vector2(c.x + (i - (marks.size() - 1) / 2.0) * 72, 36)
				var pulse := .575 + .425 * sin(_t * TAU / 2.2 + i)
				var r := 33.6 * (.8 + .25 * pulse)
				draw_circle(m, r, Color(marks[i][1], .45 * pulse), true, -1, true)
				draw_arc(m, r, 0, TAU, 40, Color(marks[i][1], pulse), 1.5, true)
				draw_circle(m, 24.5, Tone.NIGHT, true, -1, true)
				draw_texture_rect(_art[i], Rect2(m - Vector2.ONE * 20, Vector2.ONE * 40), false)
				draw_arc(m, 24.5, 0, TAU, 40, marks[i][1], 1.5, true)
			var p := _plate("map", Color(Tone.TWILIGHT, .925), 14)
			p.edge = PackedColorArray([Color(tone, .78)])
			var w := _wide(words, 20) + 25 + (_wide(str(count), 20) + 14 if count else 0.0)
			var box := Rect2(c.x - w / 2, top, w, 37)
			p.draw(get_canvas_item(), box)
			draw_string(_font(), Vector2(box.position.x + 12, top + 25), words, HORIZONTAL_ALIGNMENT_LEFT, -1, 20, Color.WHITE)
			if count:
				draw_string(_font(), Vector2(box.end.x - 12 - _wide(str(count), 20), top + 25), str(count), HORIZONTAL_ALIGNMENT_LEFT, -1, 20, tone)
		6:
			if Engine.is_editor_hint():
				draw_rect(Rect2(Vector2.ZERO, size), Color(Tone.GOLD, .4), false, 3)

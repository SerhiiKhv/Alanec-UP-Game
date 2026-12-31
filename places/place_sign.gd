@tool
class_name PlaceSign
extends BaseButton
## Табличка на картині. Посунь її мишкою, напис зміни в полі Words. Рядки з «%s» гра доповнює сама.
## Якщо заповнити Story, табличка сама показує цю розповідь.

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

## [малюнок, колір] маячків над табличкою.
var marks := []:
	set(v):
		marks = v
		# Малюнки тримаємо тут: намальоване в _draw має жити, доки табличку видно.
		_art = v.map(func(m: Array) -> Texture2D: return Ui.tex(m[0]))
		_fit()
var action := Callable()

var _art := []
var _t := 0.0
var _own := ""
var _color := Color.WHITE
var _home := Vector2.INF
static var _plate: JewelBox


func _ready() -> void:
	_own = words
	_color = tone
	_home = _foot()
	_fit()
	if not Engine.is_editor_hint():
		pressed.connect(func() -> void:
			if action.is_valid():
				action.call())


func _foot() -> Vector2:
	return position + Vector2(size.x / 2, size.y)


## Розмір за написом; низ і середина лишаються на місці.
func _fit() -> void:
	tooltip_text = words
	if not is_inside_tree():
		return
	var foot := _foot()
	size = _get_minimum_size()
	pivot_offset = Vector2(size.x / 2, size.y)
	position = foot - pivot_offset
	update_minimum_size()
	queue_redraw()


func reset() -> void:
	action = Callable()
	marks = []
	words = _own
	tone = _color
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


func tuck(box: Rect2) -> void:
	size = _get_minimum_size()
	pivot_offset = Vector2(size.x / 2, size.y)
	var half := size.x / 2 * scale.x
	var foot := _home.clamp(Vector2(box.position.x + half, box.position.y + size.y * scale.y), Vector2(box.end.x - half, box.end.y))
	position = foot - pivot_offset


func _get_minimum_size() -> Vector2:
	var w := get_theme_font(&"font", &"Button").get_string_size(words, HORIZONTAL_ALIGNMENT_LEFT, -1, 21).x + 34 + (34 if icon else 0)
	return Vector2(maxf(maxf(w if words else 48.0, 48), marks.size() * 62.0), 50 + (66 if marks else 0))


func _process(dt: float) -> void:
	_t += dt
	if marks:
		queue_redraw()


func _draw() -> void:
	if _plate == null:
		_plate = JewelBox.new()
		_plate.fill = PackedColorArray([Color(.28, .14, .38, .93), Color(.12, .06, .19, .93)])
		_plate.radius = 14
	var down := is_pressed()
	var h := size.y - 46
	for i in marks.size():
		var c := Vector2(size.x / 2 + (i - (marks.size() - 1) / 2.0) * 62, 32)
		var pulse := .5 + .5 * sin(_t * 2.6 + i)
		draw_texture_rect(Ui.halo(), Rect2(c - Vector2.ONE * (34 + 8 * pulse), Vector2.ONE * (68 + 16 * pulse)), false, Color(marks[i][1], .4 + .6 * pulse))
		draw_circle(c, 25, Tone.NIGHT, true, -1, true)
		draw_texture_rect(_art[i], Rect2(c - Vector2.ONE * 20, Vector2.ONE * 40), false)
		draw_arc(c, 25, 0, TAU, 40, marks[i][1], 2, true)
	var box := Rect2(0, h + (1 if down else 0), size.x, 44)
	draw_colored_polygon(PackedVector2Array([Vector2(size.x / 2 - 8, h + 43), Vector2(size.x / 2 + 8, h + 43), Vector2(size.x / 2, h + 51)]), tone)
	_plate.edge = PackedColorArray([tone, tone.darkened(.45), tone])
	_plate.edge_width = 2.2
	_plate.draw(get_canvas_item(), box)
	var x := 17.0
	if icon:
		draw_texture_rect(icon, Rect2(12, h + 9, 27, 27), false)
		x += 34
	draw_string(get_theme_font(&"font", &"Button"), Vector2(x, h + 30), words, HORIZONTAL_ALIGNMENT_LEFT, size.x - x - 8, 21, Color.WHITE if down else tone.lightened(.25))

class_name RealmRail
extends Control
## Бічна панель розділів: Герой, Квести, Локації, Місто, Ачівки.

signal chosen(tab: int)

const ITEMS := [["Герой", "gem_hero"], ["Квести", "gem_scroll"], ["Локації", "gem_compass"], ["Місто", "gem_castle"], ["Ачівки", "gem_trophy"]]
const WIDE := 78 * Ui.DP

var tab := -1:
	set(v):
		if v != tab:
			tab = v
			for i in _cells.size():
				_cells[i].on = i == v
				_cells[i].queue_redraw()

var _cells: Array[Cell] = []
var _back := GradientTexture2D.new()


func _init() -> void:
	custom_minimum_size.x = WIDE
	mouse_filter = MOUSE_FILTER_STOP
	_back.gradient = Gradient.new()
	_back.gradient.offsets = PackedFloat32Array([0, .5, 1])
	_back.gradient.colors = PackedColorArray([Color("241036"), Tone.NIGHT, Color("241036")])
	_back.fill_to = Vector2(0, 1)
	_back.width = 4
	_back.height = 256
	for i in ITEMS.size():
		var c := Cell.new(ITEMS[i][0], ITEMS[i][1])
		c.pressed.connect(func() -> void: chosen.emit(i))
		_cells.append(c)
		add_child(c)
	resized.connect(_place)


func _place() -> void:
	var tall := clampf((size.y - Ui.dp(16)) / ITEMS.size(), Ui.dp(48), Ui.dp(79))
	var top := (size.y - tall * ITEMS.size()) / 2
	for i in _cells.size():
		_cells[i].position = Vector2(Ui.dp(5), top + tall * i + 1.5)
		_cells[i].size = Vector2(size.x - Ui.dp(16), tall - 3)


func _draw() -> void:
	draw_texture_rect(_back, Rect2(Vector2.ZERO, size), false)
	draw_rect(Rect2(0, 0, 1.5, size.y), Tone.OLD_GOLD)


class Cell:
	extends BaseButton
	var on := false
	var _words := ""
	var _art: Texture2D
	var _down := 0.0
	static var _lit: JewelBox


	func _init(words: String, art: String) -> void:
		_words = words
		_art = Ui.tex(art)
		tooltip_text = words


	func _process(dt: float) -> void:
		var to := 1.0 if is_pressed() else 0.0
		if _down != to:
			_down = move_toward(_down, to, dt * 9)
			queue_redraw()


	func _draw() -> void:
		if _lit == null:
			_lit = JewelBox.new()
			_lit.fill = PackedColorArray([Tone.RAISED, Tone.CORE, Tone.PLUM])
			_lit.edge = PackedColorArray([Tone.GOLD, Tone.OLD_GOLD, Tone.BRONZE, Tone.GOLD])
			_lit.edge_width = 1.5
			_lit.radius = Ui.dp(12)
		var k := 1 - .045 * _down
		draw_set_transform(size * (1 - k) / 2, 0, Vector2(k, k))
		if on:
			_lit.draw(get_canvas_item(), Rect2(Vector2.ZERO, size))
			draw_rect(Rect2(size.x - Ui.dp(3), size.y / 2 - Ui.dp(12), Ui.dp(3), Ui.dp(24)), Tone.GOLD)
		var i := Ui.dp(31)
		var top := (size.y - i - Ui.dp(14)) / 2
		draw_texture_rect(_art, Rect2((size.x - i) / 2, top, i, i), false, Color(1, 1, 1, 1.0 if on else .82))
		draw_string(get_theme_font(&"font", &"Label"), Vector2(0, top + i + Ui.dp(11)), _words, HORIZONTAL_ALIGNMENT_CENTER, size.x, Ui.sp(11), Tone.GOLD if on else Tone.LILAC)

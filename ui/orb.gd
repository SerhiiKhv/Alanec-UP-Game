@tool
class_name Orb
extends Button
## Кругла самоцвітна кнопка з іконкою та лічильником.

@export var picture := "gem_gear":
	set(v):
		picture = v
		queue_redraw()
@export var hint := ""
var badge := "":
	set(v):
		badge = v
		queue_redraw()

static var _jewel: JewelBox
var _push := 0.0


func _init() -> void:
	flat = true
	custom_minimum_size = Vector2(78, 78)
	for s: StringName in [&"normal", &"hover", &"pressed", &"hover_pressed", &"disabled", &"focus"]:
		add_theme_stylebox_override(s, StyleBoxEmpty.new())


func _ready() -> void:
	tooltip_text = hint
	button_down.connect(_press.bind(1.0, .06))
	button_up.connect(_press.bind(0.0, .18))


func _press(to: float, time: float) -> void:
	create_tween().tween_method(func(v: float) -> void:
		_push = v
		queue_redraw(), _push, to, time)


func _draw() -> void:
	if _jewel == null:
		_jewel = JewelBox.new()
		_jewel.fill = PackedColorArray([Color("7a3c9e"), Color("522565"), Color("241036"), Color("632795")])
		_jewel.edge = PackedColorArray([Tone.GOLD, Tone.OLD_GOLD, Tone.BRONZE, Tone.GOLD])
		_jewel.edge_width = 2
		_jewel.radius = 400
		_jewel.gloss = .1
	var side := minf(size.x, size.y) - 6
	var c := size / 2
	draw_set_transform(c, 0, Vector2.ONE * (1 - .08 * _push))
	draw_circle(Vector2(0, 3), side / 2 + 1, Color(.03, 0, .06, .45), true, -1, true)
	_jewel.draw(get_canvas_item(), Rect2(Vector2.ONE * -side / 2, Vector2.ONE * side))
	var i := side * .64
	draw_texture_rect(Ui.tex(picture), Rect2(Vector2.ONE * -i / 2, Vector2.ONE * i), false, Color.WHITE.lerp(Tone.GOLD, _push * .5))
	if badge:
		var font := get_theme_font(&"font")
		var w := font.get_string_size(badge, HORIZONTAL_ALIGNMENT_LEFT, -1, 18).x + 16
		_jewel.draw(get_canvas_item(), Rect2(side / 2 - w + 4, side / 2 - 22, w, 25))
		draw_string(font, Vector2(side / 2 - w + 12, side / 2 - 3), badge, HORIZONTAL_ALIGNMENT_LEFT, -1, 18, Tone.GOLD)

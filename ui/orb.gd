@tool
class_name Orb
extends Button
## Кругла самоцвітна кнопка з іконкою та лічильником.

@export var picture := "gem_gear":
	set(v):
		picture = v
		queue_redraw()
@export var hint := ""
## Відступ самоцвіту від краю кнопки й розмір іконки в ньому.
@export var pad := 4.6
@export var share := .68
var badge := "":
	set(v):
		badge = v
		queue_redraw()

static var _jewel: JewelBox
var _push := 0.0


func _init() -> void:
	flat = true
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
		_jewel.fill = PackedColorArray([Tone.RAISED, Tone.MULBERRY, Color("241036"), Tone.CORE])
		_jewel.edge = PackedColorArray([Tone.GOLD, Tone.OLD_GOLD, Tone.BRONZE, Tone.GOLD])
		_jewel.edge_width = 2
		_jewel.radius = 400
	var side := minf(size.x, size.y) - pad * 2
	var c := size / 2
	draw_set_transform(c, 0, Vector2.ONE * (1 - .045 * _push))
	_jewel.draw(get_canvas_item(), Rect2(Vector2.ONE * -side / 2, Vector2.ONE * side))
	var i := side * share
	draw_texture_rect(Ui.tex(picture), Rect2(Vector2.ONE * -i / 2, Vector2.ONE * i), false, Color.WHITE.lerp(Tone.GOLD, _push * .5))
	if badge:
		draw_set_transform(Vector2.ZERO)
		var font := get_theme_font(&"font", &"Calm")
		var w := font.get_string_size(badge, HORIZONTAL_ALIGNMENT_LEFT, -1, 17).x + 16
		_jewel.draw(get_canvas_item(), Rect2(size.x - w, size.y - 25, w, 25))
		draw_string(font, Vector2(size.x - w + 8, size.y - 6), badge, HORIZONTAL_ALIGNMENT_LEFT, -1, 17, Tone.GOLD)

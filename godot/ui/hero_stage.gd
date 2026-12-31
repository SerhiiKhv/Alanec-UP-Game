class_name HeroStage
extends Control
## Герой у рамці з краєвидом тераси.

var _back := TextureRect.new()
var _hero := StandingHero.new()
var _frame := JewelBox.new()
var _t := 0.0


func _init(look: Look, tall := 0.0) -> void:
	custom_minimum_size.y = tall
	size_flags_horizontal = SIZE_EXPAND_FILL
	size_flags_vertical = SIZE_EXPAND_FILL
	clip_contents = true
	mouse_filter = MOUSE_FILTER_PASS
	_back.set_anchors_preset(PRESET_FULL_RECT)
	_back.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_back.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	_back.texture = Ui.tex("alanec_day" if Game.air.light >= .25 else "alanec_night")
	_back.modulate = Color(.62, .56, .72)
	_back.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_back)
	_hero.key = look.key
	add_child(_hero)
	var rim := Control.new()
	rim.set_anchors_preset(PRESET_FULL_RECT)
	rim.mouse_filter = MOUSE_FILTER_IGNORE
	_frame.fill = PackedColorArray([Color(.06, .03, .1, 0), Color(.06, .03, .1, 0), Color(.06, .03, .1, .75)])
	_frame.edge = PackedColorArray([Tone.GOLD, Tone.OLD_GOLD, Tone.BRONZE, Tone.GOLD])
	_frame.edge_width = 2
	_frame.radius = 3
	_frame.corners = true
	rim.draw.connect(func() -> void: _frame.draw(rim.get_canvas_item(), Rect2(Vector2.ZERO, rim.size)))
	add_child(rim)
	resized.connect(_place)


func _ready() -> void:
	_hero.sparkle = Game.armory.effects
	_hero.light(Game.air)
	_place()


func show_look(look: Look) -> void:
	_hero.key = look.key
	_place()


func _place() -> void:
	if not is_node_ready():
		return
	var ratio := float(_hero.texture.get_height()) / _hero.texture.get_width()
	var h := minf(size.y * .95, size.x * .96 * ratio)
	_hero.scale = Vector2.ONE * h
	_hero.position = Vector2(size.x / 2, size.y * .975 - h)


func _process(dt: float) -> void:
	_t += dt
	_hero.advance(minf(dt, .08), Game.air.breeze(_t) * .6)

class_name GearTile
extends BaseButton
## Річ у рамці своєї рідкості: сяйво, малюнок, значок класу, покращення, якість, стан.

const SHIFT := [0, 87, -46, -119, -52, 103, 91, -82, 0, 92, -173, 117, -106, 29]
const CREST := ["w1", "m1", "x1", "g1", "h1", "t1", "q1", "s1", "l1", "k1", "b1", "z1", "y1"]

static var _paints := {}
static var _slot: JewelBox

var item: Item
## Порожній слот показує обрис звичайної речі.
var slot := 0
var level := 100
var detailed := true
## Лежить на прилавку: без рамки, з тінню під річчю.
var bare := false
var is_new := false
var locked := false
var chosen := false:
	set(v):
		chosen = v
		queue_redraw()

var _art := TextureRect.new()
var _top := Control.new()


func _init(i: Item, side := 96.0, slot_ := 0) -> void:
	item = i
	slot = i.slot if i else slot_
	custom_minimum_size = Vector2(side, side)
	mouse_filter = MOUSE_FILTER_PASS
	_art.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_art.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	_art.mouse_filter = MOUSE_FILTER_IGNORE
	_art.set_anchors_preset(PRESET_FULL_RECT)
	_top.mouse_filter = MOUSE_FILTER_IGNORE
	_top.set_anchors_preset(PRESET_FULL_RECT)
	_top.draw.connect(_draw_notes)
	add_child(_art)
	add_child(_top)


func _ready() -> void:
	_art.texture = Ui.tex(item.art() if item else Item.make(0, slot, 0).art())
	var margin: float = size.x * [.1, .08, .05, .05, .05][item.tier] if item else size.x * .12
	_art.offset_left = margin
	_art.offset_top = margin
	_art.offset_right = -margin
	_art.offset_bottom = -margin
	if item:
		_art.material = _paint(item)
	_art.modulate.a = .25 if item == null else .42 if item.broken or level < Item.MIN_LEVEL[item.tier] else 1.0
	button_down.connect(func() -> void: create_tween().tween_property(_art, "scale", Vector2.ONE * .94, .06))
	button_up.connect(func() -> void: create_tween().tween_property(_art, "scale", Vector2.ONE, .15))
	resized.connect(func() -> void: _art.pivot_offset = _art.size / 2)


static func _paint(i: Item) -> ShaderMaterial:
	var soft := i.slot == 5 or i.slot == 6
	var key: Variant = "steel" if i.tier == 1 and not soft else i.family if i.tier >= 2 and i.family >= 2 and not soft else 0
	if key is int and (key == 0 or SHIFT[key - 1] == 0):
		return null
	if not _paints.has(key):
		var m := ShaderMaterial.new()
		m.shader = preload("res://shaders/gear.gdshader")
		if key is String:
			m.set_shader_parameter(&"steel", true)
		else:
			m.set_shader_parameter(&"shift", deg_to_rad(SHIFT[key - 1]))
		_paints[key] = m
	return _paints[key]


static func _prepare() -> void:
	_slot = JewelBox.new()
	_slot.fill = PackedColorArray([Color("3b1a50"), Color("241036"), Color("161022")])
	_slot.radius = 13


func _draw() -> void:
	if bare:
		draw_set_transform(Vector2(size.x / 2, size.y * .985), 0, Vector2(1, .143))
		draw_circle(Vector2.ZERO, size.x * .42, Color(Tone.NIGHT, .6), true, -1, true)
		return
	if _slot == null:
		_prepare()
	var tone: Color = Tone.TIERS[item.tier] if item else Tone.BRONZE
	_slot.edge = PackedColorArray([tone, tone.darkened(.35), tone]) if item else PackedColorArray([Color(Tone.BRONZE, .6)])
	_slot.edge_width = 3.0 if item and item.tier >= 3 else 2.0
	_slot.draw(get_canvas_item(), Rect2(Vector2.ZERO, size))
	if item == null or item.tier == 0:
		return
	draw_texture_rect(Ui.halo(), Rect2(size * .04, size * .92), false, Color(tone, .16 * item.tier))
	if item.tier >= 3:
		var c := size / 2
		var d := size.x
		var ray := Tone.GOLD if item.tier == 4 else tone
		draw_arc(c, d * .395, 0, TAU, 48, Color(ray, .55), d * .012, true)
		var n := 16 if item.tier == 4 else 8
		for i in n:
			var dir := Vector2.from_angle(TAU * i / n)
			draw_line(c + dir * d * .365, c + dir * d * (.465 if i % 2 == 0 else .414), Color(ray, .7), d * .014, true)


func _note(at: Vector2, words: String, ink: Color, back: Color, side: int) -> void:
	var font := get_theme_font(&"font", &"Calm")
	var fs := 16
	var w := font.get_string_size(words, HORIZONTAL_ALIGNMENT_LEFT, -1, fs).x + 8
	var box := Rect2(at - Vector2(w if side > 0 else 0.0, 0), Vector2(w, 20))
	_top.draw_rect(box, back)
	_top.draw_string(font, box.position + Vector2(4, 15), words, HORIZONTAL_ALIGNMENT_LEFT, -1, fs, ink)


func _draw_notes() -> void:
	if item == null or bare:
		return
	var s := size
	var dark := Color(.086, .063, .133, .9)
	if item.family >= 2 and s.x > 60:
		var k := s.x * .24
		_top.draw_rect(Rect2(5, s.y - k - 5, k, k), dark)
		_top.draw_texture_rect(Ui.tex("skill_" + CREST[item.family - 2]), Rect2(6, s.y - k - 4, k - 2, k - 2), false)
	if item.upgrade > 0:
		_note(Vector2(s.x - 4, 4), "+%d" % item.upgrade, Tone.GOLD, dark, 1)
	if detailed:
		_note(Vector2(s.x - 4, s.y - 24), "%d%%" % item.quality, Tone.IVORY, dark, 1)
		if level < Item.MIN_LEVEL[item.tier]:
			_note(Vector2(4, 4), "Рів. %d" % Item.MIN_LEVEL[item.tier], Tone.GOLD, dark, -1)
		elif is_new:
			_note(Vector2(4, 4), "Нова", Color.WHITE, Color("632795"), -1)
	if locked:
		_lock(Vector2(s.x - 14, s.y * .5))
	if item.broken:
		_top.draw_texture_rect(Ui.tex("ic_broken"), Rect2(s * .5 - Vector2(18, 18), Vector2(36, 36)), false)
	if chosen:
		_top.draw_rect(Rect2(Vector2.ZERO, s).grow(-3), Color(Tone.GOLD, .2))
		_top.draw_polyline(PackedVector2Array([s * Vector2(.3, .52), s * Vector2(.45, .66), s * Vector2(.72, .34)]), Tone.GOLD, 6, true)


func _lock(at: Vector2) -> void:
	_top.draw_arc(at - Vector2(0, 5), 5, PI, TAU, 10, Tone.GOLD, 2.4, true)
	_top.draw_rect(Rect2(at - Vector2(7, 5), Vector2(14, 11)), Tone.GOLD)

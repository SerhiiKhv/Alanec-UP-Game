class_name SkillTree
extends Control
## Стежки навичок: самоцвіти з'єднані світлими лініями.

const STEP := 122.0
const GEM := 74.0

var _tone := Tone.GOLD
var _links := []
var _nodes := []


func _init(list: Array, tone: Color, chosen: String, pick: Callable) -> void:
	_tone = tone
	size_flags_horizontal = SIZE_EXPAND_FILL
	mouse_filter = MOUSE_FILTER_PASS
	var place := {}
	var column := -1
	var deep := 0
	var loose: bool = list.size() > 0 and list[0].branch == "SECRET"
	for i in list.size():
		var s: Dictionary = list[i]
		if loose:
			place[s.id] = Vector2i(i % 3, i / 3)
		elif s.previous and place.has(s.previous):
			place[s.id] = place[s.previous] + Vector2i(0, 1)
			_links.append([s.previous, s.id])
		else:
			column += 1
			place[s.id] = Vector2i(column, 0)
		deep = maxi(deep, place[s.id].y + 1)
	custom_minimum_size.y = deep * STEP + 16
	var columns := 3 if loose else maxi(1, column + 1)
	var b: Dictionary = Game.world.w.build
	var q := Game.world.hero()
	for s: Dictionary in list:
		var gem := Gem.new(s, b.learned.get(s.id, 0), Realm.lacking(b, s, q) == "", b.equipped.has(s.id), tone, s.id == chosen)
		gem.pressed.connect(func() -> void: pick.call(s.id))
		_nodes.append([gem, place[s.id], columns])
		add_child(gem)
	resized.connect(_lay)
	_lay()


func _lay() -> void:
	for n: Array in _nodes:
		var w: float = size.x / n[2]
		n[0].position = Vector2(w * n[1].x, 12 + STEP * n[1].y)
		n[0].size = Vector2(w, STEP - 6)
	queue_redraw()


func _draw() -> void:
	draw_texture_rect(Ui.halo(), Rect2(Vector2(-40, -40), size + Vector2(80, 80)), false, Color(_tone, .13))
	for i in 60:
		var at := Vector2(((i * 137) % 251) / 251.0 * size.x, ((i * i * 7 + 13 * i) % 257) / 257.0 * size.y)
		draw_circle(at, 1.6 if i % 5 == 0 else .9, Color(_tone, .45 if i % 5 == 0 else .2))
	var by := {}
	for n: Array in _nodes:
		by[n[0].id] = n[0]
	for l: Array in _links:
		var a: Gem = by[l[0]]
		var from := a.position + Vector2(a.size.x / 2, GEM)
		var to: Vector2 = by[l[1]].position + Vector2(a.size.x / 2, 0)
		var lit := a.level > 0
		draw_line(from, to, Color(_tone, .22), 9, true)
		draw_line(from, to, _tone if lit else Tone.STONE, 2.4, true)


class Gem:
	extends BaseButton
	var id := ""
	var level := 0
	var _name := ""
	var _ready_ := false
	var _worn := false
	var _tone := Tone.GOLD
	var _on := false
	var _great := false


	func _init(s: Dictionary, lv: int, open: bool, worn: bool, tone: Color, on: bool) -> void:
		id = s.id
		_name = s.name
		level = lv
		_ready_ = open
		_worn = worn
		_tone = tone
		_on = on
		_great = s.kind == "ULTIMATE"
		mouse_filter = MOUSE_FILTER_PASS
		var l := Ui.label(_name, 17, Tone.GOLD if lv else Color.WHITE if open else Tone.DIM)
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		l.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
		l.set_anchors_and_offsets_preset(PRESET_BOTTOM_WIDE)
		l.offset_top = -40
		l.mouse_filter = MOUSE_FILTER_IGNORE
		add_child(l)


	func _draw() -> void:
		var c := Vector2(size.x / 2, GEM / 2)
		var rim: Color = Tone.GOLD if _on or level else _tone if _ready_ else Tone.BRONZE
		if level or _ready_ or _on:
			draw_texture_rect(Ui.halo(), Rect2(c - Vector2.ONE * GEM * .72, Vector2.ONE * GEM * 1.44), false, Color(rim, .75 if _on else .45))
		draw_circle(c, GEM * .44, Tone.NIGHT.lightened(.06), true, -1, true)
		var icon := Ui.tex(Realm.skill_icon(id))
		draw_texture_rect(icon, Rect2(c - Vector2.ONE * GEM * .34, Vector2.ONE * GEM * .68), false, Color(1, 1, 1, 1.0 if level or _ready_ else .45))
		draw_arc(c, GEM * .44, 0, TAU, 48, rim, 3.4 if _on else 2.0, true)
		draw_arc(c, GEM * .385, 0, TAU, 48, Color(rim, .4), 1, true)
		if _great:
			var r := GEM * .56
			draw_polyline(PackedVector2Array([c - Vector2(0, r), c + Vector2(r, 0), c + Vector2(0, r), c - Vector2(r, 0), c - Vector2(0, r)]), rim, 2, true)
		var font := get_theme_font(&"font", &"Label")
		for q: Array in [[Vector2(.36, .34), str(level) if level else "+" if _ready_ else "", rim], [Vector2(-.36, -.34), "✓" if _worn else "", Tone.MINT]]:
			if q[1]:
				var at: Vector2 = c + q[0] * GEM
				draw_circle(at, 13, Tone.NIGHT, true, -1, true)
				draw_arc(at, 13, 0, TAU, 24, q[2], 1.5, true)
				var w := font.get_string_size(q[1], HORIZONTAL_ALIGNMENT_LEFT, -1, 18).x
				draw_string(font, at + Vector2(-w / 2, 6), q[1], HORIZONTAL_ALIGNMENT_LEFT, -1, 18, q[2])

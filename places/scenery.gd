class_name Scenery
extends GameWindow
## Місце на весь екран: картина, назва, позначки на предметах, аркуш із подробицями праворуч.

var picture := TextureRect.new()
## Ключ місця в data/places.json: назва початкової картини.
var place_key := ""
## Таблички на картині для майстерні: {id, words, x, y, fixed, node}.
var placed: Array[Dictionary] = []
var living := LivingArt.new()
var _tag := ""
var _fixed := true
var _spots := Control.new()
var _sheet := MarginContainer.new()
var _bar := HBoxContainer.new()
var _name := ""
var _queued := false
var _dust := []
var _t := 0.0


func _init(title: String, art: String, tint := false) -> void:
	super(title)
	_name = title
	_card.queue_free()
	_center.visible = false
	place_key = art
	picture.texture = Ui.tex(Places.art(art))
	picture.set_anchors_preset(PRESET_FULL_RECT)
	picture.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	picture.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	picture.mouse_filter = MOUSE_FILTER_IGNORE
	if tint and Game.air.light < .25:
		picture.modulate = Color(.56, .56, .84)
	add_child(picture)
	add_child(living)
	var shade := ColorRect.new()
	shade.set_anchors_preset(PRESET_FULL_RECT)
	shade.mouse_filter = MOUSE_FILTER_IGNORE
	shade.material = preload("res://places/shade.tres")
	add_child(shade)
	for layer: Control in [_spots, _sheet]:
		layer.set_anchors_preset(PRESET_FULL_RECT)
		layer.mouse_filter = MOUSE_FILTER_IGNORE
		add_child(layer)
	_bar.set_anchors_and_offsets_preset(PRESET_TOP_WIDE)
	_bar.offset_left = 14
	_bar.offset_right = -14
	_bar.offset_top = 8
	_bar.add_theme_constant_override("separation", 14)
	_bar.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_bar)
	for i in 26:
		_dust.append([randf(), randf(), randf_range(.4, 1), randf() * TAU])
	picture.draw.connect(_draw_dust)
	Game.changed.connect(redraw)


func _ready() -> void:
	Screens.windows.append(self)
	resized.connect(redraw)
	_draw_now()
	modulate.a = 0
	create_tween().tween_property(self, "modulate:a", 1, .22)


func _process(dt: float) -> void:
	_t += dt
	picture.queue_redraw()
	var art := picture.texture.get_size()
	var k := maxf(size.x / art.x, size.y / art.y)
	living.fit(art_name(), art, (size - art * k) / 2, k)
	living.step(dt)
	FxGroup.tick(_t)


## Назва картини, яку зараз видно.
func art_name() -> String:
	return picture.texture.resource_path.get_file().get_basename()


## Порошинки світла, що ліниво пливуть угору.
func _draw_dust() -> void:
	for d: Array in _dust:
		var at := Vector2(fposmod(d[0] + sin(_t * .2 + d[3]) * .02, 1), fposmod(d[1] - _t * .008 * d[2], 1)) * picture.size
		var a: float = (.5 + .5 * sin(_t * d[2] + d[3])) * .5
		picture.draw_texture_rect(Ui.halo(), Rect2(at - Vector2.ONE * 7 * d[2], Vector2.ONE * 14 * d[2]), false, Color(1, .9, .7, a))


func redraw() -> void:
	if not _queued:
		_queued = true
		_draw_now.call_deferred()


func _draw_now() -> void:
	_queued = false
	if _closing or not is_inside_tree():
		return
	var at := 0
	for s: ScrollContainer in _sheet.find_children("*", "ScrollContainer", true, false):
		at = s.scroll_vertical
	placed.clear()
	Ui.clear(_spots)
	Ui.clear(_sheet)
	Ui.clear(_bar)
	var head := Ui.label(_name, 29, Tone.GOLD, false)
	head.add_theme_constant_override("outline_size", 8)
	head.add_theme_color_override("font_outline_color", Color(Tone.NIGHT, .8))
	_bar.add_child(head)
	for c: Control in extras():
		_bar.add_child(c)
	_bar.add_child(Ui.button("Закрити", close, "gem_back"))
	place()
	if at > 0:
		await get_tree().process_frame
		await get_tree().process_frame
		for s: ScrollContainer in _sheet.find_children("*", "ScrollContainer", true, false):
			s.scroll_vertical = at


## Позначки й аркуш; перевизначає кожне місце.
func place() -> void:
	pass


## Що показати вгорі біля кнопки виходу.
func extras() -> Array:
	return []


func open(w: GameWindow) -> void:
	get_parent().add_child(w)


func wallet() -> Control:
	var p := Ui.panel(WorkshopWindow.purse())
	p.size_flags_horizontal = SIZE_SHRINK_END
	return p


## Точка картини у точку екрана.
func on_art(x: float, y: float) -> Vector2:
	var art := picture.texture.get_size()
	var k := maxf(size.x / art.x, size.y / art.y)
	return (size - art * k) / 2 + Vector2(x, y) * art * k


## Ім'я наступної таблички для майстерні. fixed: напис сталий, його можна змінити.
func tag(id: String, fixed := true) -> Scenery:
	_tag = id
	_fixed = fixed
	return self


## Табличка на картині. marks: [малюнок, колір] маячків над нею.
func spot(x: float, y: float, words: String, action: Callable, tone := Tone.GOLD, marks: Array = [], icon := "") -> void:
	var id := _tag if _tag else words
	var own := Places.spot(place_key, id)
	if _fixed:
		words = own.get("text", words)
	x = own.get("x", x)
	y = own.get("y", y)
	var s := Spot.new(words, tone, marks, icon)
	placed.append({"id": id, "words": words, "x": x, "y": y, "fixed": _fixed and words != "", "node": s})
	_tag = ""
	_fixed = true
	s.pressed.connect(action)
	_spots.add_child(s)
	s.reset_size()
	var at := on_art(x, y)
	s.position = Vector2(clampf(at.x - s.size.x / 2, 8, size.x - s.size.x - 8), clampf(at.y - s.size.y + 26, 64, size.y - s.size.y - 8))


## Дрібниця, яку можна роздивитися.
func curio(q: Dictionary) -> void:
	tag(q.title).spot(q.x, q.y, "", func() -> void: GameWindow.tell(get_parent(), q.title, q.text), Tone.FROST, [], "gem_eye")


## Аркуш праворуч, частка ширини екрана.
func sheet(kids: Array, share := .47) -> void:
	for m: Array in [["left", size.x * (1 - share)], ["right", 14], ["top", 74], ["bottom", 12]]:
		_sheet.add_theme_constant_override("margin_" + m[0], int(m[1]))
	var p := Ui.panel(Ui.scroll(Ui.column(kids, 11)), &"Board")
	_sheet.add_child(p)
	_hug(p, .0)


## Те саме ліворуч і праворуч: коротка картка й довгий аркуш.
func sheets(left: Array, right: Array, share := .56) -> void:
	for m: String in ["left", "right", "bottom"]:
		_sheet.add_theme_constant_override("margin_" + m, 14)
	_sheet.add_theme_constant_override("margin_top", 74)
	var a := Ui.panel(Ui.scroll(Ui.column(left)), &"Board")
	a.size_flags_stretch_ratio = (1 - share) / share
	var b := Ui.panel(Ui.scroll(Ui.column(right)), &"Board")
	_sheet.add_child(Ui.row([a, b], 14))
	_hug(a, 1.0)
	_hug(b, 1.0)


## Аркуш не більший за свій вміст: решту місця лишає картині. low: 1 — стоїть унизу.
func _hug(p: PanelContainer, low: float) -> void:
	p.mouse_filter = MOUSE_FILTER_STOP
	p.size_flags_vertical = SIZE_SHRINK_END if low > .5 else SIZE_SHRINK_BEGIN
	var inside := p.get_child(0).get_child(0) as Control
	var fit := func() -> void:
		p.custom_minimum_size.y = minf(inside.get_combined_minimum_size().y + 34, size.y - 86)
	inside.minimum_size_changed.connect(fit)
	fit.call()


class Spot:
	extends BaseButton
	var _words := ""
	var _tone := Tone.GOLD
	var _marks := []
	var _icon: Texture2D
	var _t := 0.0
	static var _plate: JewelBox


	func _init(words: String, tone: Color, marks: Array, icon: String) -> void:
		_words = words
		_tone = tone
		_marks = marks.map(func(m: Array) -> Array: return [Ui.tex(m[0]), m[1]])
		_icon = Ui.tex(icon) if icon else null
		tooltip_text = words
		if _plate == null:
			_plate = JewelBox.new()
			_plate.fill = PackedColorArray([Color(.28, .14, .38, .93), Color(.12, .06, .19, .93)])
			_plate.radius = 14


	func _get_minimum_size() -> Vector2:
		var w := get_theme_font(&"font", &"Button").get_string_size(_words, HORIZONTAL_ALIGNMENT_LEFT, -1, 21).x + 34 + (34 if _icon else 0)
		return Vector2(maxf(maxf(w if _words else 48.0, 48), _marks.size() * 62.0), 50 + (66 if _marks else 0))


	func _process(dt: float) -> void:
		_t += dt
		if _marks:
			queue_redraw()


	func _draw() -> void:
		var down := is_pressed()
		var h := size.y - 46
		for i in _marks.size():
			var c := Vector2(size.x / 2 + (i - (_marks.size() - 1) / 2.0) * 62, 32)
			var pulse := .5 + .5 * sin(_t * 2.6 + i)
			draw_texture_rect(Ui.halo(), Rect2(c - Vector2.ONE * (34 + 8 * pulse), Vector2.ONE * (68 + 16 * pulse)), false, Color(_marks[i][1], .4 + .6 * pulse))
			draw_circle(c, 25, Tone.NIGHT, true, -1, true)
			draw_texture_rect(_marks[i][0], Rect2(c - Vector2.ONE * 20, Vector2.ONE * 40), false)
			draw_arc(c, 25, 0, TAU, 40, _marks[i][1], 2, true)
		var box := Rect2(0, h + (1 if down else 0), size.x, 44)
		draw_colored_polygon(PackedVector2Array([Vector2(size.x / 2 - 8, h + 43), Vector2(size.x / 2 + 8, h + 43), Vector2(size.x / 2, h + 51)]), _tone)
		_plate.edge = PackedColorArray([_tone, _tone.darkened(.45), _tone])
		_plate.edge_width = 2.2
		_plate.draw(get_canvas_item(), box)
		var x := 17.0
		if _icon:
			draw_texture_rect(_icon, Rect2(12, h + 9, 27, 27), false)
			x += 34
		draw_string(get_theme_font(&"font", &"Button"), Vector2(x, h + 30), _words, HORIZONTAL_ALIGNMENT_LEFT, size.x - x - 8, 21, Color.WHITE if down else _tone.lightened(.25))

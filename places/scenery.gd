class_name Scenery
extends GameWindow
## Місце на весь екран. Вигляд — сцена з places/scenes: картина, ефекти й таблички.
## Тут поведінка: що робить кожна табличка, назва вгорі, аркуш із подробицями.

var view: PlaceView
var _tint := false
var _shade := TextureRect.new()
var _over := Control.new()
var _sheet := MarginContainer.new()
var _bar := HBoxContainer.new()
var _name := ""
var _queued := false
## Що робить «Закрити» на відкритому аркуші.
var _leave := Callable()
var _shown := ""


## scene: назва файла в places/scenes. open_air: місце просто неба, темнішає вночі й не має тіні згори та знизу.
func _init(title: String, scene: String, open_air := false) -> void:
	super(title)
	kind = Kind.PAGE
	bare = true
	mouse_filter = MOUSE_FILTER_STOP
	clip_contents = true
	_name = title
	_tint = open_air
	_shade.texture = _dusk()
	_shade.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_shade.visible = not open_air
	_shade.mouse_filter = MOUSE_FILTER_IGNORE
	for layer: Control in [_over, _sheet]:
		layer.set_anchors_preset(PRESET_FULL_RECT)
		layer.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_over)
	_bar.set_anchors_and_offsets_preset(PRESET_TOP_WIDE)
	_bar.offset_left = Ui.dp(9)
	_bar.offset_right = -Ui.dp(9)
	_bar.offset_top = Ui.dp(5)
	_bar.add_theme_constant_override("separation", int(Ui.dp(7)))
	_bar.mouse_filter = MOUSE_FILTER_IGNORE
	add_child(_bar)
	add_child(_sheet)
	show_scene(scene)
	Game.changed.connect(redraw)


static func _dusk() -> GradientTexture2D:
	var g := GradientTexture2D.new()
	g.gradient = Gradient.new()
	g.gradient.offsets = PackedFloat32Array([0, .23, .72, 1])
	g.gradient.colors = PackedColorArray([Color(Tone.NIGHT, .672), Color(Tone.NIGHT, 0), Color(Tone.NIGHT, 0), Color(Tone.NIGHT, .578)])
	g.fill_to = Vector2(0, 1)
	g.width = 4
	g.height = 256
	return g


func _frame() -> void:
	_card = _sheet


## Показати іншу сцену цього самого місця.
func show_scene(scene: String) -> void:
	var path := "res://places/scenes/%s.tscn" % scene
	if view and view.scene_file_path == path:
		return
	if view:
		view.remove_child(_shade)
		view.queue_free()
	view = load(path).instantiate()
	add_child(view)
	move_child(view, 0)
	# Тінь лежить на картині, але під табличками.
	view.add_child(_shade)
	view.move_child(_shade, view.get_node(^"Signs").get_index())
	if _tint and Game.air.light < .5:
		(view.get_node(^"Picture") as Sprite2D).modulate *= Color(.75, .72, .97)


func _ready() -> void:
	Screens.windows.append(self)
	resized.connect(redraw)
	_draw_now()
	arrive()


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
	view.clear()
	Ui.clear(_over)
	Ui.clear(_sheet)
	Ui.clear(_bar)
	_leave = Callable()
	for c: Control in lead():
		_bar.add_child(c)
	var gap := Control.new()
	gap.size_flags_horizontal = SIZE_EXPAND_FILL
	gap.mouse_filter = MOUSE_FILTER_IGNORE
	_bar.add_child(gap)
	for c: Control in extras():
		_bar.add_child(c)
	place()
	if _closing:
		return
	if _sheet.get_child_count() == 0:
		_shown = ""
	for s in view.signs():
		if s.story and not s.action.is_valid():
			s.use(func() -> void: open(CurioWindow.new(view, s)))
	frame_view()
	if at > 0:
		await get_tree().process_frame
		await get_tree().process_frame
		for s: ScrollContainer in _sheet.find_children("*", "ScrollContainer", true, false):
			s.scroll_vertical = at


## Як картина лягає на екран.
func frame_view() -> void:
	view.fit(size)
	view.tuck(size)
	_shade.scale = Vector2.ONE / view.scale
	_shade.position = -view.position / view.scale
	_shade.size = size + Vector2(2, 2)


## Справи табличок і аркуш; перевизначає кожне місце.
func place() -> void:
	pass


## Ліворуч угорі: вихід із назвою місця.
func lead() -> Array:
	return [Ui.marker("‹  " + _name, close)]


## Що показати вгорі праворуч.
func extras() -> Array:
	return []


## Ставить кнопку чи смужку в кут екрана.
func pin(c: Control, corner: LayoutPreset, gap: float) -> void:
	_over.add_child(c)
	c.reset_size()
	c.set_anchors_and_offsets_preset(corner, PRESET_MODE_MINSIZE, int(gap))


func open(w: GameWindow) -> void:
	get_parent().add_child(w)


## Спершу закривається аркуш, потім саме місце.
func close() -> void:
	if _leave.is_valid():
		var go := _leave
		_leave = Callable()
		go.call()
	else:
		super()


## Гаманець на темній смужці.
func wallet() -> Control:
	var p := Ui.panel(Ui.wallet(), &"Purse")
	p.size_flags_horizontal = SIZE_SHRINK_END
	p.size_flags_vertical = SIZE_SHRINK_CENTER
	return p


## Дає справу табличці зі сцени. words: власний напис або доповнення замість «%s».
func plate(id: String, action: Callable, tone := Color.TRANSPARENT, marks: Array = [], words := "") -> void:
	view.sign_of(id).use(action, tone, marks, words)


## Аркуш посередині поверх місця. leave спрацює від «Закрити ×» і від кнопки «Назад».
## as_: Kind.SHEET фіолетовий на всю висоту, Kind.READING темний за вмістом. low: лежить унизу, як на столі.
func sheet(title: String, kids: Array, leave: Callable, as_ := Kind.SHEET, width := 0.0, low := false) -> void:
	_leave = leave
	var gap := int(Ui.dp(9))
	for m: String in ["left", "right", "top", "bottom"]:
		_sheet.add_theme_constant_override("margin_" + m, gap)
	var veil := ColorRect.new()
	veil.color = Color(Tone.NIGHT, .27 if low else VEILS[as_])
	veil.top_level = false
	var room := size - Vector2.ONE * gap * 2
	var name_ := Ui.glow(title, 18 if as_ == Kind.SHEET else 19)
	name_.size_flags_horizontal = SIZE_EXPAND_FILL
	var shut := Ui.button("Закрити  ×", close, "", &"Quiet")
	shut.custom_minimum_size.y = Ui.dp(44)
	var p := PanelContainer.new()
	p.theme_type_variation = CARDS[as_]
	p.size_flags_horizontal = SIZE_SHRINK_CENTER
	p.size_flags_vertical = SIZE_SHRINK_END if low else SIZE_SHRINK_CENTER
	p.custom_minimum_size.x = minf(width if width > 0 else Ui.dp(650) if as_ == Kind.SHEET else Ui.dp(540), room.x)
	var inside: Control
	if as_ == Kind.SHEET:
		inside = Ui.scroll(Ui.column(kids, 14))
		p.custom_minimum_size.y = room.y
	else:
		inside = FitScroll.new(Ui.column(kids, 15), room.y - Ui.dp(66))
	p.add_child(Ui.column([Ui.row([name_, shut]), inside], 8))
	var back := Control.new()
	back.set_anchors_preset(PRESET_FULL_RECT)
	back.mouse_filter = MOUSE_FILTER_IGNORE
	_sheet.add_child(back)
	veil.position = Vector2(-gap, -gap)
	veil.size = size
	back.add_child(veil)
	_sheet.add_child(p)
	if _shown != title:
		_shown = title
		_pop(p)


static func _pop(p: Control) -> void:
	p.modulate.a = .25
	await p.get_tree().process_frame
	if not is_instance_valid(p):
		return
	p.pivot_offset = p.size / 2
	p.scale = Vector2.ONE * .954
	var t := p.create_tween().set_parallel().set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
	t.tween_property(p, "modulate:a", 1, .2)
	t.tween_property(p, "scale", Vector2.ONE, .205)


## Картка праворуч поверх картини, частка ширини екрана.
func side(kids: Array, share := .45) -> void:
	for m: Array in [["left", size.x * (1 - share)], ["right", Ui.dp(10)], ["top", Ui.dp(51)], ["bottom", Ui.dp(8)]]:
		_sheet.add_theme_constant_override("margin_" + m[0], int(m[1]))
	var p := Ui.panel(FitScroll.new(Ui.column(kids, 14), size.y - Ui.dp(82)))
	p.size_flags_vertical = SIZE_SHRINK_CENTER
	p.mouse_filter = MOUSE_FILTER_STOP
	_sheet.add_child(p)


## Дві колонки просто на картині: коротка довідка .39 і довгий список, кожна гортається сама.
func panes(left: Array, right: Array, share := .39) -> void:
	for m: Array in [["left", Ui.dp(4)], ["right", Ui.dp(10)], ["top", Ui.dp(6)], ["bottom", 0]]:
		_sheet.add_theme_constant_override("margin_" + m[0], int(m[1]))
	var a := Ui.scroll(Ui.column(left, 12))
	a.size_flags_stretch_ratio = share / (1 - share)
	_sheet.add_child(Ui.row([a, Ui.scroll(Ui.column(right, 14))], 18))


## Кнопка розмови з мешканцем: портрет, ім'я, привітання.
static func talk_button(who: String) -> Button:
	var q := Game.world.people()
	var level := Story.trust(q, who)
	var fresh := Story.can_talk(q, who)
	var b := Button.new()
	b.theme_type_variation = &"Tab"
	b.custom_minimum_size.x = Ui.dp(212)
	b.pressed.connect(func() -> void: Screens.open(ResidentWindow.new(who)))
	var hello := Ui.say(Story.greeting(who, level, Game.air.sun), 12)
	hello.max_lines_visible = 2
	hello.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	return Ui.fit(b, Ui.row([FaceTile.portrait(TalkPanel.PORTRAITS[who], Ui.dp(36), true),
		Ui.column([Ui.say(Story.row("residents", who).title + (" · Розмова  ✦" if fresh else " · Розмова"), 13, Tone.GOLD, true), hello], 0)], 9), Vector2(8, 7))

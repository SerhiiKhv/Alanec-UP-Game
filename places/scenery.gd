class_name Scenery
extends GameWindow
## Місце на весь екран. Вигляд — сцена з places/scenes: картина, ефекти й таблички.
## Тут поведінка: що робить кожна табличка, назва вгорі, аркуш із подробицями праворуч.

var view: PlaceView
var _tint := false
var _over := Control.new()
var _sheet := MarginContainer.new()
var _bar := HBoxContainer.new()
var _name := ""
var _queued := false


## scene: назва файла в places/scenes. tint: картина темнішає вночі.
func _init(title: String, scene: String, tint := false) -> void:
	super(title)
	_name = title
	_tint = tint
	_card.queue_free()
	_center.visible = false
	for layer: Control in [_over, _sheet]:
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
	show_scene(scene)
	Game.changed.connect(redraw)


## Показати іншу сцену цього самого місця.
func show_scene(scene: String) -> void:
	var path := "res://places/scenes/%s.tscn" % scene
	if view and view.scene_file_path == path:
		return
	if view:
		view.queue_free()
	view = load(path).instantiate()
	add_child(view)
	move_child(view, _over.get_index())
	if _tint and Game.air.light < .25:
		(view.get_node(^"Picture") as Sprite2D).modulate *= Color(.56, .56, .84)


func _ready() -> void:
	Screens.windows.append(self)
	resized.connect(redraw)
	_draw_now()
	modulate.a = 0
	create_tween().tween_property(self, "modulate:a", 1, .22)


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
	var head := Ui.label(_name, 29, Tone.GOLD, false)
	head.add_theme_constant_override("outline_size", 8)
	head.add_theme_color_override("font_outline_color", Color(Tone.NIGHT, .8))
	_bar.add_child(head)
	for c: Control in extras():
		_bar.add_child(c)
	_bar.add_child(Ui.button("Закрити", close, "gem_back"))
	place()
	if _closing:
		return
	for s in view.signs():
		if s.story and not s.action.is_valid():
			s.use(GameWindow.tell.bind(get_parent(), s.title, s.story))
	view.fit(size)
	view.tuck(size)
	if at > 0:
		await get_tree().process_frame
		await get_tree().process_frame
		for s: ScrollContainer in _sheet.find_children("*", "ScrollContainer", true, false):
			s.scroll_vertical = at


## Справи табличок і аркуш; перевизначає кожне місце.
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


## Дає справу табличці зі сцени. words: власний напис або доповнення замість «%s».
func plate(id: String, action: Callable, tone := Color.TRANSPARENT, marks: Array = [], words := "") -> void:
	view.sign_of(id).use(action, tone, marks, words)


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

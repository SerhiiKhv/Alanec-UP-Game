class_name LiveWindow
extends GameWindow
## Вікно, що перебудовується після кожної зміни прогресу й пам'ятає, куди його прогорнули.

var _queued := false


func _init(title: String, width := 1276.0, height := 592.0) -> void:
	super(title, width, height)
	Game.changed.connect(redraw)


func _ready() -> void:
	_draw_now()
	super()


## Уміст вікна.
func build() -> Control:
	return Control.new()


func redraw() -> void:
	if not _queued:
		_queued = true
		_draw_now.call_deferred()


func _draw_now() -> void:
	_queued = false
	if _closing:
		return
	var at := {}
	for s: ScrollContainer in _scrolls():
		at[at.size()] = s.scroll_vertical
	Ui.clear(body)
	body.add_child(build())
	if at.values().any(func(v: int) -> bool: return v > 0):
		await get_tree().process_frame
		await get_tree().process_frame
		var now := _scrolls()
		if now.size() == at.size():
			for i in now.size():
				now[i].scroll_vertical = at[i]


func _scrolls() -> Array:
	return body.find_children("*", "ScrollContainer", true, false)


## Перемикання вкладки: новий уміст починається згори.
func fresh() -> void:
	for s: ScrollContainer in _scrolls():
		s.scroll_vertical = 0
	redraw()


func open(w: GameWindow) -> void:
	get_parent().add_child(w)


## Два стовпці: коротка довідка й робочий список, кожен гортається сам.
static func panes(left: Array, right: Array, share := .62) -> Control:
	var a := Ui.scroll(Ui.column(left))
	a.size_flags_stretch_ratio = share
	var both := Ui.row([a, Ui.scroll(Ui.column(right))], 16)
	both.size_flags_vertical = SIZE_EXPAND_FILL
	return both
